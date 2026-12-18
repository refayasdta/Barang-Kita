package com.barangkita.barang_kita.service;

import com.barangkita.barang_kita.entity.Item;
import com.barangkita.barang_kita.repository.ItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ItemService {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");

    private final ItemRepository itemRepository;

    @Autowired
    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    public List<Item> getAllItems() {
        return itemRepository.findAll();
    }

    public Item getItemById(int id) {
        return itemRepository.findById(id).orElse(null);
    }

    public Item saveItem(Item item) {
        return itemRepository.save(item);
    }

    public void deleteItem(int id) {
        itemRepository.deleteById(id);
    }

    public List<Item> searchItem(String keyword) {
        List<Item> allItems = itemRepository.findAll();
        return filterAndRankItems(allItems, keyword);
    }

    List<Item> filterAndRankItems(List<Item> items, String keyword) {
        String normalizedQuery = normalizeText(keyword);
        if (normalizedQuery.isEmpty()) {
            return items;
        }

        String compactQuery = normalizedQuery.replace(" ", "");
        List<String> queryTokens = tokenize(normalizedQuery);
        if (queryTokens.isEmpty()) {
            return items;
        }

        List<ScoredItem> scored = new ArrayList<>();
        for (Item item : items) {
            int score = scoreItem(item, normalizedQuery, compactQuery, queryTokens);
            if (score > 0) {
                scored.add(new ScoredItem(item, score));
            }
        }

        scored.sort(Comparator
                .comparingInt(ScoredItem::score).reversed()
                .thenComparing(si -> safeLower(si.item().getNama_item())));

        List<Item> results = new ArrayList<>(scored.size());
        for (ScoredItem si : scored) {
            results.add(si.item());
        }
        return results;
    }

    private int scoreItem(Item item, String normalizedQuery, String compactQuery, List<String> queryTokens) {
        String normName = normalizeText(item.getNama_item());
        String normDesc = normalizeText(item.getDeskripsi());
        String normSeller = normalizeText(item.getAdminUsername());

        String compactName = normName.replace(" ", "");
        String compactDesc = normDesc.replace(" ", "");
        String compactSeller = normSeller.replace(" ", "");

        List<String> nameWords = tokenize(normName);
        List<String> descWords = tokenize(normDesc);
        List<String> sellerWords = tokenize(normSeller);

        int score = 0;
        boolean hasStrongMatch = false;

        // Full-query bonuses
        if (!normName.isEmpty()) {
            if (normName.equals(normalizedQuery) || (compactQuery.length() >= 2 && compactName.equals(compactQuery))) {
                score += 220;
                hasStrongMatch = true;
            } else if (normName.startsWith(normalizedQuery)) {
                score += 130;
                hasStrongMatch = true;
            } else if (normName.contains(normalizedQuery)
                    || (compactQuery.length() >= 3 && compactName.contains(compactQuery))) {
                score += 85;
                hasStrongMatch = true;
            }
        }

        if (!normDesc.isEmpty() && (normDesc.contains(normalizedQuery)
                || (compactQuery.length() >= 4 && compactDesc.contains(compactQuery)))) {
            score += 35;
            hasStrongMatch = true;
        }

        if (!normSeller.isEmpty() && (normSeller.contains(normalizedQuery)
                || (compactQuery.length() >= 3 && compactSeller.contains(compactQuery)))) {
            score += 30;
            hasStrongMatch = true;
        }

        // Per-token scoring (supports out-of-order words, partial words, and typos)
        int matchedTokens = 0;
        int nameMatchedTokens = 0;
        int directMatchedTokens = 0;

        for (String token : queryTokens) {
            TokenMatch nameMatch = matchField(token, normName, compactName, nameWords, true);
            TokenMatch descMatch = matchField(token, normDesc, compactDesc, descWords, false);
            TokenMatch sellerMatch = matchField(token, normSeller, compactSeller, sellerWords, false);

            int tokenScore = 0;
            if (nameMatch.score > 0) {
                tokenScore += nameMatch.score;
                nameMatchedTokens++;
                if (nameMatch.direct) {
                    hasStrongMatch = true;
                    directMatchedTokens++;
                } else {
                    hasStrongMatch = true; // fuzzy match in item name is strong enough to include
                }
            }
            if (descMatch.score > 0) {
                tokenScore += descMatch.score;
                if (descMatch.direct) {
                    hasStrongMatch = true;
                    directMatchedTokens++;
                }
            }
            if (sellerMatch.score > 0) {
                tokenScore += sellerMatch.score;
                if (sellerMatch.direct) {
                    hasStrongMatch = true;
                    directMatchedTokens++;
                }
            }

            if (tokenScore > 0) {
                matchedTokens++;
                score += tokenScore;
            }
        }

        if (matchedTokens == 0 && !hasStrongMatch) {
            return 0;
        }

        // Avoid noisy matches where only a single weak fuzzy description hit occurred
        if (!hasStrongMatch && matchedTokens * 2 < queryTokens.size()) {
            return 0;
        }

        // Coverage bonuses for multi-word queries
        if (queryTokens.size() > 1) {
            if (matchedTokens == queryTokens.size()) {
                score += 50 * queryTokens.size();
            } else {
                score += (int) Math.round(25.0 * matchedTokens / queryTokens.size());
            }

            if (nameMatchedTokens == queryTokens.size()) {
                score += 40;
            }
            if (directMatchedTokens == queryTokens.size()) {
                score += 20;
            }
        }

        return score;
    }

    private TokenMatch matchField(String token, String normText, String compactText, List<String> words, boolean isName) {
        if (normText.isEmpty()) {
            return TokenMatch.NONE;
        }

        int exactWeight = isName ? 55 : 22;
        int prefixWeight = isName ? 42 : 17;
        int substringWeight = isName ? 30 : 12;
        int fuzzy1Weight = isName ? 22 : 9;
        int fuzzy2Weight = isName ? 13 : 5;

        // 1. Exact word match
        for (String w : words) {
            if (w.equals(token)) {
                return new TokenMatch(exactWeight, true);
            }
        }

        // 2. Word prefix match
        for (String w : words) {
            if (w.startsWith(token)) {
                return new TokenMatch(prefixWeight, true);
            }
        }

        // 3. Substring match (including compact form for hyphen/space differences)
        if (normText.contains(token) || (token.length() >= 3 && compactText.contains(token))) {
            return new TokenMatch(substringWeight, true);
        }

        // 4. Typo-tolerant fuzzy match (Damerau-Levenshtein)
        int minLen = isName ? 3 : 4;
        if (token.length() >= minLen) {
            int maxAllowedDist = token.length() >= 6 ? 2 : 1;
            int bestDist = Integer.MAX_VALUE;

            for (String w : words) {
                if (w.length() < minLen) {
                    continue;
                }
                if (Math.abs(w.length() - token.length()) <= maxAllowedDist) {
                    int dist = damerauLevenshtein(token, w, maxAllowedDist);
                    if (dist <= maxAllowedDist && isAcceptableFuzzy(token, w, dist)) {
                        bestDist = Math.min(bestDist, dist);
                    }
                }
                // Prefix fuzzy match for partial words with a typo (e.g. "kompt" -> "komputer")
                if (token.length() >= 4 && w.length() > token.length()) {
                    String prefix = w.substring(0, token.length());
                    int dist = damerauLevenshtein(token, prefix, 1);
                    if (dist <= 1) {
                        bestDist = Math.min(bestDist, 1);
                    }
                }
                if (bestDist == 1) {
                    break;
                }
            }

            if (bestDist == 1) {
                return new TokenMatch(fuzzy1Weight, false);
            }
            if (bestDist == 2) {
                return new TokenMatch(fuzzy2Weight, false);
            }
        }

        return TokenMatch.NONE;
    }

    private boolean isAcceptableFuzzy(String token, String word, int dist) {
        if (token.length() == 3) {
            // For 3-letter tokens, require same starting letter or exact transposition
            return dist == 1 && (token.charAt(0) == word.charAt(0) || isTransposition(token, word));
        }
        return true;
    }

    private boolean isTransposition(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int diffs = 0;
        int first = -1;
        int second = -1;
        for (int i = 0; i < a.length(); i++) {
            if (a.charAt(i) != b.charAt(i)) {
                diffs++;
                if (diffs == 1) first = i;
                else if (diffs == 2) second = i;
                else return false;
            }
        }
        return diffs == 2 && second == first + 1
                && a.charAt(first) == b.charAt(second)
                && a.charAt(second) == b.charAt(first);
    }

    static int damerauLevenshtein(String a, String b, int maxDist) {
        int lenA = a.length();
        int lenB = b.length();
        if (Math.abs(lenA - lenB) > maxDist) {
            return maxDist + 1;
        }

        int[][] dp = new int[lenA + 1][lenB + 1];
        for (int i = 0; i <= lenA; i++) dp[i][0] = i;
        for (int j = 0; j <= lenB; j++) dp[0][j] = j;

        for (int i = 1; i <= lenA; i++) {
            int rowMin = Integer.MAX_VALUE;
            for (int j = 1; j <= lenB; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int val = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
                if (i > 1 && j > 1
                        && a.charAt(i - 1) == b.charAt(j - 2)
                        && a.charAt(i - 2) == b.charAt(j - 1)) {
                    val = Math.min(val, dp[i - 2][j - 2] + 1);
                }
                dp[i][j] = val;
                if (val < rowMin) {
                    rowMin = val;
                }
            }
            if (rowMin > maxDist) {
                return maxDist + 1;
            }
        }
        return dp[lenA][lenB];
    }

    static String normalizeText(String input) {
        if (input == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        String stripped = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        String lower = stripped.toLowerCase(Locale.ROOT);
        return NON_ALPHANUMERIC.matcher(lower).replaceAll(" ").trim();
    }

    private static List<String> tokenize(String normalizedText) {
        if (normalizedText.isEmpty()) {
            return List.of();
        }
        Set<String> unique = new LinkedHashSet<>(Arrays.asList(normalizedText.split("\\s+")));
        unique.remove("");
        return new ArrayList<>(unique);
    }

    private static String safeLower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private record TokenMatch(int score, boolean direct) {
        static final TokenMatch NONE = new TokenMatch(0, false);
    }

    private record ScoredItem(Item item, int score) {}
}