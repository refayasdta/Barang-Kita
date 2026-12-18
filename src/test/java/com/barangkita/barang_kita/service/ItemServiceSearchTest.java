package com.barangkita.barang_kita.service;

import com.barangkita.barang_kita.entity.Item;
import com.barangkita.barang_kita.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ItemServiceSearchTest {

    private ItemRepository itemRepository;
    private ItemService itemService;
    private List<Item> catalog;

    @BeforeEach
    void setUp() {
        itemRepository = mock(ItemRepository.class);
        itemService = new ItemService(itemRepository);

        Item sneakers = createItem(1, "Sepatu Running Nike Air", "Nyaman untuk olahraga lari harian warna hitam", "tokobudi");
        Item tshirt = createItem(2, "T-Shirt Polos Hitam", "Kaos katun combed 30s lembut dan adem", "azaria");
        Item laptop = createItem(3, "Laptop ASUS Vivobook 15", "Komputer jinjing ringan untuk kerja dan kuliah", "techstore");
        Item bag = createItem(4, "Tas Ransel Anti Air", "Cocok untuk sekolah, kampus, dan traveling", "tokobudi");

        catalog = List.of(sneakers, tshirt, laptop, bag);
        when(itemRepository.findAll()).thenReturn(catalog);
    }

    private Item createItem(int id, String name, String desc, String seller) {
        Item item = new Item(name, 100000, desc, null);
        item.setId_item(id);
        item.setAdminUsername(seller);
        item.setStok(5);
        return item;
    }

    @Test
    void caseInsensitiveMatch() {
        List<Item> results = itemService.searchItem("sepatu");
        assertEquals(1, results.size());
        assertEquals("Sepatu Running Nike Air", results.get(0).getNama_item());

        List<Item> upper = itemService.searchItem("LAPTOP");
        assertEquals(1, upper.size());
        assertEquals("Laptop ASUS Vivobook 15", upper.get(0).getNama_item());
    }

    @Test
    void multiWordOutOfOrderMatch() {
        List<Item> results = itemService.searchItem("air nike sepatu");
        assertFalse(results.isEmpty());
        assertEquals("Sepatu Running Nike Air", results.get(0).getNama_item());
    }

    @Test
    void punctuationAndCompactMatch() {
        List<Item> results = itemService.searchItem("tshirt");
        assertEquals(1, results.size());
        assertEquals("T-Shirt Polos Hitam", results.get(0).getNama_item());
    }

    @Test
    void descriptionAndSellerMatch() {
        List<Item> descResults = itemService.searchItem("olahraga");
        assertEquals(1, descResults.size());
        assertEquals("Sepatu Running Nike Air", descResults.get(0).getNama_item());

        List<Item> sellerResults = itemService.searchItem("techstore");
        assertEquals(1, sellerResults.size());
        assertEquals("Laptop ASUS Vivobook 15", sellerResults.get(0).getNama_item());
    }

    @Test
    void typoTolerantFuzzyMatch() {
        List<Item> deletionTypo = itemService.searchItem("spatu");
        assertEquals(1, deletionTypo.size());
        assertEquals("Sepatu Running Nike Air", deletionTypo.get(0).getNama_item());

        List<Item> transpositionTypo = itemService.searchItem("lpatop");
        assertEquals(1, transpositionTypo.size());
        assertEquals("Laptop ASUS Vivobook 15", transpositionTypo.get(0).getNama_item());
    }

    @Test
    void nameMatchesRankHigherThanDescriptionMatches() {
        // "hitam" is in T-Shirt's name AND in Sepatu's description
        List<Item> results = itemService.searchItem("hitam");
        assertEquals(2, results.size());
        assertEquals("T-Shirt Polos Hitam", results.get(0).getNama_item());
        assertEquals("Sepatu Running Nike Air", results.get(1).getNama_item());
    }

    @Test
    void blankOrWhitespaceReturnsAllItems() {
        assertEquals(catalog.size(), itemService.searchItem("").size());
        assertEquals(catalog.size(), itemService.searchItem("   ").size());
        assertEquals(catalog.size(), itemService.searchItem(null).size());
    }

    @Test
    void unrelatedQueryReturnsEmpty() {
        List<Item> results = itemService.searchItem("qwertyuiop");
        assertTrue(results.isEmpty());
    }
}
