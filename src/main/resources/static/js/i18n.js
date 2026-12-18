// File: src/main/resources/static/js/i18n.js

(function () {
    const STORAGE_KEY = 'lang';

    const UK_FLAG_SVG = `<svg xmlns="http://www.w3.org/2000/svg" width="26" height="18" viewBox="0 0 60 36" aria-hidden="true">
        <clipPath id="bk-uk-clip"><rect width="60" height="36" rx="4"/></clipPath>
        <g clip-path="url(#bk-uk-clip)">
            <rect width="60" height="36" fill="#012169"/>
            <path d="M0,0 L60,36 M60,0 L0,36" stroke="#FFFFFF" stroke-width="7.2"/>
            <path d="M0,0 L60,36 M60,0 L0,36" stroke="#C8102E" stroke-width="3.6"/>
            <path d="M30,0 V36 M0,18 H60" stroke="#FFFFFF" stroke-width="11"/>
            <path d="M30,0 V36 M0,18 H60" stroke="#C8102E" stroke-width="6.4"/>
        </g>
    </svg>`;

    const ID_FLAG_SVG = `<svg xmlns="http://www.w3.org/2000/svg" width="26" height="18" viewBox="0 0 60 36" aria-hidden="true">
        <clipPath id="bk-id-clip"><rect width="60" height="36" rx="4"/></clipPath>
        <g clip-path="url(#bk-id-clip)">
            <rect width="60" height="18" y="0" fill="#CE1126"/>
            <rect width="60" height="18" y="18" fill="#FFFFFF"/>
        </g>
    </svg>`;

    const translations = {
        id: {
            // Common & Navbar
            'nav.searchPlaceholder': 'Cari produk...',
            'nav.searchTitle': 'Cari',
            'nav.searchClear': 'Hapus pencarian',
            'nav.profile': 'Profile',
            'nav.adminPanel': 'Admin Panel',
            'nav.cart': 'Keranjang',
            'nav.viewOrders': 'Lihat Pesanan',
            'nav.langSwitchTitle': 'Bahasa Indonesia (Klik untuk ubah ke English)',
            'common.loading': 'Memuat...',
            'common.loadingData': 'Memuat data...',
            'common.loadingProducts': 'Memuat produk...',
            'common.viewDetail': 'Lihat Detail',
            'common.product': 'Produk',
            'common.productNotFound': 'Produk tidak ditemukan',
            'common.cancel': 'Batal',
            'common.save': 'Simpan',
            'common.saving': 'Menyimpan...',
            'common.delete': 'Hapus',
            'common.edit': 'Edit',
            'common.close': 'Tutup',
            'common.reset': 'Reset',
            'common.total': 'Total',
            'common.subtotal': 'Subtotal',
            'common.status': 'Status',
            'common.connectionError': 'Koneksi gagal.',
            'common.connectionErrorRetry': 'Koneksi gagal. Coba lagi.',
            'common.sessionExpired': 'Sesi Anda telah berakhir. Silakan login kembali.',
            'common.sessionInvalid': 'Sesi tidak valid, silakan login ulang.',
            'common.footerRights': '© 2026 Barang Kita. All rights reserved.',
            'common.aboutUs': 'Tentang Kami',
            'common.backToHome': 'Kembali ke Beranda',
            'common.notSet': 'Belum diatur',
            'common.user': 'Pengguna',
            'common.by': 'by',

            // Home
            'home.pageTitle': 'BarangKita - Belanja Mudah',
            'home.heroTitle': 'Selamat Datang di<br>barangkita',
            'home.heroSubtitle': 'Belanja Mudah, Harga Bersahabat, Barang Berkualitas',
            'home.emptyItems': 'Belum ada produk :(',
            'home.loadError': 'Gagal memuat produk. Coba lagi nanti.',
            'home.searchResultsCount': 'Menampilkan {count} produk untuk "{keyword}"',
            'home.searchNoResults': 'Tidak ada produk yang cocok dengan "{keyword}"',
            'home.searchNoResultsHint': 'Coba gunakan kata kunci yang lebih singkat, umum, atau cek ejaan Anda.',
            'home.showAllProducts': 'Tampilkan Semua Produk',

            // Item Detail
            'detail.pageTitle': 'Detail Produk - BarangKita',
            'detail.descLabel': 'Deskripsi Produk',
            'detail.noDesc': 'Tidak ada deskripsi.',
            'detail.addToCart': 'Tambah ke Keranjang',
            'detail.otherProducts': 'Produk Lain',
            'detail.notFound': 'Produk tidak ditemukan.',
            'detail.noOtherProducts': 'Tidak ada produk lain.',
            'detail.loadOtherError': 'Gagal memuat produk lain.',
            'detail.addedToCart': 'Produk ditambahkan ke keranjang!',
            'detail.alreadyInCart': 'Produk sudah ada di keranjang!',
            'detail.alreadyInCartBtn': 'Sudah di Keranjang',
            'detail.addToCartError': 'Gagal menambahkan ke keranjang.',

            // Cart
            'cart.pageTitle': 'Keranjang - BarangKita',
            'cart.loading': 'Memuat keranjang...',
            'cart.loadError': 'Gagal memuat keranjang.',
            'cart.emptyText': 'Keranjangmu masih kosong!',
            'cart.startShopping': 'Mulai Belanja',
            'cart.qtyLabel': 'Kuantitas: {qty}',
            'cart.unitPrice': 'Harga Satuan',
            'cart.selectAll': 'Pilih Semua ({count})',
            'cart.totalItems': 'Total ({count} produk)',
            'cart.checkout': 'Checkout',
            'cart.itemDeleted': 'Item dihapus dari keranjang',
            'cart.deleteError': 'Gagal menghapus item',
            'cart.selectFirst': 'Pilih item terlebih dahulu',

            // Checkout
            'checkout.pageTitle': 'Checkout - BarangKita',
            'checkout.loading': 'Memuat data checkout...',
            'checkout.loadCartError': 'Gagal memuat data cart',
            'checkout.shippingAddress': 'Alamat Pengiriman',
            'checkout.addressNotSet': 'Alamat belum diatur',
            'checkout.addressEmptyPrompt': 'Alamat belum diatur. Silakan update profile Anda.',
            'checkout.qty': 'Jumlah: {qty}',
            'checkout.unitPrice': 'Harga Satuan',
            'checkout.shippingOptionsTitle': 'Opsi Pengiriman (dari Bandung)',
            'checkout.shippingOptionsSub': 'Tarif dihitung real-time via RajaOngkir berdasarkan kota/kecamatan tujuan ({weight} kg)',
            'checkout.destPlaceholder': 'Cari kota, kecamatan, atau kode pos tujuan...',
            'checkout.searchDestBtn': 'Cari Tujuan',
            'checkout.enterDestNotice': 'Masukkan kota/kecamatan tujuan untuk melihat tarif pengiriman dari Bandung.',
            'checkout.minCharsToast': 'Masukkan minimal 2 karakter kota/kecamatan.',
            'checkout.searchingRegion': 'Mencari wilayah...',
            'checkout.searchDestError': 'Gagal mencari tujuan pengiriman.',
            'checkout.regionNotFound': 'Wilayah tidak ditemukan. Coba nama kota atau kode pos.',
            'checkout.searchConnError': 'Koneksi gagal saat mencari wilayah tujuan.',
            'checkout.calculatingShipping': 'Menghitung ongkos kirim dari Bandung...',
            'checkout.calcError': 'Gagal menghitung ongkos kirim.',
            'checkout.destDetected': 'Tujuan terdeteksi: {label}',
            'checkout.noCouriers': 'Tidak ada layanan kurir tersedia untuk wilayah ini. Coba cari kota/kecamatan lain.',
            'checkout.shippingServerError': 'Gagal menghubungi server ongkos kirim. Coba lagi.',
            'checkout.rateLimitEndpoint': 'Terlalu banyak permintaan cek ongkir. Silakan tunggu sebentar dan coba lagi.',
            'checkout.rateLimitBurst': 'Anda terlalu sering mencari wilayah/ongkir baru. Silakan tunggu beberapa menit sebelum mencoba lagi.',
            'checkout.rateLimitUserDaily': 'Batas harian pencarian wilayah baru Anda telah tercapai. Kota yang sudah tersimpan tetap bisa digunakan, atau coba lagi besok.',
            'checkout.rateLimitGlobalDaily': 'Kuota harian layanan cek ongkir baru sedang penuh. Silakan coba lagi besok atau pilih kota utama.',
            'checkout.estPrefix': 'Estimasi',
            'checkout.paymentSummary': 'Ringkasan Pembayaran',
            'checkout.productSubtotal': 'Subtotal Produk',
            'checkout.shippingSubtotal': 'Subtotal Pengiriman',
            'checkout.totalPayment': 'Total Pembayaran',
            'checkout.backToCart': 'Kembali ke Keranjang',
            'checkout.confirmPayment': 'Konfirmasi Pembayaran',
            'checkout.selectShippingFirst': 'Silakan pilih layanan pengiriman terlebih dahulu.',
            'checkout.processing': 'Memproses...',
            'checkout.orderFailed': 'Gagal memproses pesanan. Coba lagi.',

            // Final Checkout (Payment)
            'payment.pageTitle': 'Pembayaran - BarangKita',
            'payment.totalBill': 'Total Tagihan',
            'payment.orderBadge': 'Pesanan #{id}',
            'payment.instruction': 'Silakan transfer sesuai dengan nominal di atas ke salah satu rekening di bawah ini.<br><strong>Klik kartu untuk menyalin nomor rekening.</strong>',
            'payment.accountHolderPrefix': 'a.n',
            'payment.uploadTitle': 'Upload Bukti Transfer',
            'payment.uploadSubtitle': 'Setelah melakukan transfer, upload foto atau tangkapan layar bukti transfer agar admin dapat segera memverifikasi pesanan Anda.',
            'payment.chooseImage': 'Pilih Gambar Bukti',
            'payment.changeImage': 'Ganti Gambar Bukti',
            'payment.sendProof': 'Kirim Bukti Transfer',
            'payment.uploading': 'Mengunggah...',
            'payment.sent': 'Terkirim',
            'payment.alreadyUploaded': 'Bukti transfer sudah diupload. Menunggu verifikasi admin.',
            'payment.uploadSuccessStatus': 'Bukti transfer berhasil diupload! Menunggu verifikasi admin.',
            'payment.uploadSuccessToast': 'Bukti transfer berhasil diupload!',
            'payment.uploadFailed': 'Gagal mengupload bukti transfer.',
            'payment.uploadConnError': 'Koneksi gagal saat mengupload bukti transfer.',
            'payment.viewOrderHistory': 'Lihat Riwayat Pesanan',
            'payment.copiedToast': 'Nomor rekening berhasil disalin!',
            'payment.copyError': 'Gagal menyalin nomor rekening.',

            // Login & Register
            'login.pageTitle': 'BarangKita - Login',
            'login.title': 'Login',
            'login.emailPlaceholder': 'Email',
            'login.passwordPlaceholder': 'Password',
            'login.loginBtn': 'LOGIN',
            'login.registerTitle': 'Registrasi',
            'login.fullNamePlaceholder': 'Nama Lengkap',
            'login.registerBtn': 'REGISTER',
            'login.welcomeBack': 'Selamat datang kembali di',
            'login.noAccount': 'Belum punya akun?',
            'login.hiWelcome': 'Hai, Selamat datang di',
            'login.haveAccount': 'Sudah punya akun?',
            'login.fillAllFields': 'Harap isi semua kolom.',
            'login.invalidCreds': 'Email atau password salah.',
            'login.serverConnError': 'Koneksi gagal. Pastikan server berjalan.',
            'login.registeredSuccess': 'Berhasil mendaftar! Silakan login.',
            'login.registerFailed': 'Registrasi gagal.',
            'login.pwReqLength': 'Min. 8 karakter',
            'login.pwReqUpper': 'Huruf besar (A-Z)',
            'login.pwReqLower': 'Huruf kecil (a-z)',
            'login.pwReqDigit': 'Angka (0-9)',
            'login.pwReqSpecial': 'Karakter spesial (!@#$%)',
            'login.pwReqNoSpace': 'Tanpa spasi',
            'login.pwWeak': 'Password belum memenuhi semua syarat keamanan.',
            'login.pwTooLong': 'Password maksimal 72 karakter.',
            'login.pwStrengthWeak': 'Lemah',
            'login.pwStrengthMedium': 'Sedang',
            'login.pwStrengthStrong': 'Kuat',
            'login.tooManyLoginAttempts': 'Terlalu banyak percobaan login. Silakan tunggu {seconds} detik.',
            'login.tooManyRegisterAttempts': 'Terlalu banyak percobaan registrasi. Silakan tunggu {seconds} detik.',

            // Profile
            'profile.pageTitle': 'Profile Saya - BarangKita',
            'profile.loading': 'Memuat profile...',
            'profile.phone': 'Nomor Telepon',
            'profile.address': 'Alamat',
            'profile.orderHistory': 'Riwayat Pesanan',
            'profile.editProfile': 'Edit Profile',
            'profile.logout': 'Logout',
            'profile.loggedOut': 'Berhasil logout!',

            // Edit Profile
            'editProfile.pageTitle': 'Edit Profile - BarangKita',
            'editProfile.changePhoto': 'Ubah foto',
            'editProfile.fullName': 'Nama Lengkap',
            'editProfile.username': 'Username',
            'editProfile.enterDataPlaceholder': 'Masukkan data',
            'editProfile.phone': 'Nomor Telepon',
            'editProfile.address': 'Alamat',
            'editProfile.addressPlaceholder': 'Masukkan alamat lengkap...',
            'editProfile.saveProfile': 'Simpan Profile',
            'editProfile.changePasswordTitle': 'Ubah Password',
            'editProfile.oldPassword': 'Password Lama',
            'editProfile.oldPasswordPlaceholder': 'Masukkan password saat ini',
            'editProfile.newPassword': 'Password Baru',
            'editProfile.newPasswordPlaceholder': 'Masukkan password baru',
            'editProfile.confirmPassword': 'Konfirmasi Password Baru',
            'editProfile.confirmPasswordPlaceholder': 'Ulangi password baru',
            'editProfile.saveNewPassword': 'Simpan Password Baru',
            'editProfile.usernameRequired': 'Username wajib diisi!',
            'editProfile.fullNameRequired': 'Nama lengkap wajib diisi!',
            'editProfile.savedSuccess': 'Profile berhasil disimpan!',
            'editProfile.saveError': 'Gagal menyimpan profile.',
            'editProfile.fillAllPassword': 'Harap isi semua kolom password!',
            'editProfile.passwordMismatch': 'Password baru dan konfirmasi tidak cocok!',
            'editProfile.passwordChanged': 'Password berhasil diubah!',
            'editProfile.passwordChangeError': 'Gagal mengubah password.',
            'editProfile.networkError': 'Koneksi gagal jaringan.',

            // Order History
            'orders.pageTitle': 'Riwayat Pesanan - BarangKita',
            'orders.loading': 'Memuat riwayat pesanan...',
            'orders.loadError': 'Gagal memuat riwayat pesanan.',
            'orders.empty': 'Anda belum memiliki riwayat pesanan.',
            'orders.defaultItemName': 'Pesanan BarangKita',
            'orders.statusConfirmed': 'Selesai',
            'orders.statusCancelled': 'Dibatalkan',
            'orders.statusPending': 'Menunggu',
            'orders.backToList': 'Kembali ke Riwayat Pesanan',
            'orders.orderDetail': 'Detail Pesanan',
            'orders.orderDate': 'Tanggal Pesanan: {date}',
            'orders.sectionProduct': 'PRODUK',
            'orders.sectionShipping': 'PENGIRIMAN',
            'orders.sectionPrice': 'RINCIAN HARGA',
            'orders.sectionProof': 'BUKTI TRANSFER',
            'orders.itemDetailNotFound': 'Detail item tidak ditemukan.',
            'orders.addressNotFilled': 'Alamat tidak diisi',
            'orders.shippingAddress': 'Alamat Pengiriman',
            'orders.courier': 'Kurir',
            'orders.courierNotSet': 'Belum ditentukan',
            'orders.trackingNumber': 'Nomor Resi',
            'orders.trackingNotAvailable': 'Belum tersedia',
            'orders.subtotalQty': 'Subtotal ({count} produk)',
            'orders.shippingCost': 'Ongkos Kirim',
            'orders.totalPayment': 'Total Pembayaran',
            'orders.clickToZoom': 'Klik untuk memperbesar',
            'orders.proofVerified': 'Pembayaran telah diverifikasi admin.',
            'orders.proofWaiting': 'Bukti transfer sudah diupload. Menunggu verifikasi admin.',
            'orders.viewFullImage': 'Lihat Gambar Penuh',
            'orders.replaceProof': 'Ganti Bukti Transfer',
            'orders.proofNotUploadedPending': 'Anda belum mengupload bukti transfer untuk pesanan ini.',
            'orders.proofNotUploadedOther': 'Tidak ada bukti transfer yang diupload.',
            'orders.uploadProofBtn': 'Upload Bukti Transfer',
            'orders.viewBankAccounts': 'Lihat Nomor Rekening',
            'orders.proofUploadSuccess': 'Bukti transfer berhasil diupload!',
            'orders.proofUploadError': 'Gagal mengupload bukti transfer.',
            'orders.proofUploadConnError': 'Koneksi gagal saat mengupload.',

            // Tentang Kami (About Us)
            'about.pageTitle': 'Tentang Kami - BarangKita',
            'about.heading': 'Tentang Kami',
            'about.subtitle': 'Kenali tim di balik <span class="brand-text">barangkita</span> — platform belanja online terpercaya<br>buatan anak bangsa.',

            // Admin Dashboard
            'adminDash.pageTitle': 'Admin Dashboard - BarangKita',
            'adminDash.inventoryTitle': 'Inventaris Produk',
            'adminDash.totalProducts': '{count} total produk dalam database',
            'adminDash.addNewProduct': '+ Tambah Produk Baru',
            'adminDash.emptyProducts': 'Belum ada produk. Tambahkan produk pertama!',
            'adminDash.loadError': 'Gagal memuat produk.',
            'adminDash.soldOut': 'SOLD OUT',
            'adminDash.modalAddTitle': 'Tambah Produk Baru',
            'adminDash.modalEditTitle': 'Edit Produk',
            'adminDash.fieldName': 'Nama Produk',
            'adminDash.fieldNamePlaceholder': 'Masukkan nama produk',
            'adminDash.fieldPrice': 'Harga (Rp)',
            'adminDash.fieldPricePlaceholder': 'Contoh: 150000',
            'adminDash.fieldStock': 'Stok Produk',
            'adminDash.fieldStockPlaceholder': 'Contoh: 10',
            'adminDash.fieldDesc': 'Deskripsi',
            'adminDash.fieldDescPlaceholder': 'Deskripsi produk...',
            'adminDash.fieldImage': 'Upload Gambar Produk (Opsional)',
            'adminDash.fieldImageHint': 'Jika kosong, gambar lama (saat edit) tidak akan berubah.',
            'adminDash.cropTitle': 'Atur Crop Gambar (1:1)',
            'adminDash.cropSub': 'Geser gambar untuk memposisikan, gunakan slider atau scroll untuk zoom',
            'adminDash.zoom': 'Zoom',
            'adminDash.previewLabel': 'Preview Kartu Produk',
            'adminDash.noImage': 'Belum ada gambar',
            'adminDash.previewHint': 'Tampilan kartu saat dipublikasikan di beranda',
            'adminDash.deleteTitle': 'Hapus Produk?',
            'adminDash.deleteConfirmDefault': 'Apakah kamu yakin ingin menghapus produk ini? Tindakan ini tidak bisa dibatalkan.',
            'adminDash.deleteConfirmNamed': 'Apakah kamu yakin ingin menghapus "{name}"? Tindakan ini tidak bisa dibatalkan.',
            'adminDash.yesDelete': 'Ya, Hapus',
            'adminDash.requiredFields': 'Nama, harga, dan stok wajib diisi!',
            'adminDash.updatedToast': 'Produk berhasil diupdate!',
            'adminDash.addedToast': 'Produk berhasil ditambahkan!',
            'adminDash.saveError': 'Gagal menyimpan produk.',
            'adminDash.deletedToast': 'Produk berhasil dihapus!',
            'adminDash.deleteError': 'Gagal menghapus produk.',

            // Admin Orders
            'adminOrders.pageTitle': 'Manajemen Pesanan - BarangKita',
            'adminOrders.allOrders': 'Semua Pesanan',
            'adminOrders.totalOrders': '{count} total pesanan',
            'adminOrders.loadingOrders': 'Memuat pesanan...',
            'adminOrders.emptyOrders': 'Belum ada pesanan.',
            'adminOrders.loadError': 'Gagal memuat pesanan.',
            'adminOrders.colId': 'ID',
            'adminOrders.colCustomer': 'Pelanggan',
            'adminOrders.colProduct': 'Produk',
            'adminOrders.colDate': 'Tanggal',
            'adminOrders.colTotal': 'Total',
            'adminOrders.colStatus': 'Status',
            'adminOrders.colCourier': 'Kurir',
            'adminOrders.courierPlaceholder': 'Contoh: JNE Express, J&T, SiCepat...',
            'adminOrders.colTracking': 'Nomor Resi',
            'adminOrders.trackingPlaceholder': 'Masukkan nomor resi...',
            'adminOrders.colProof': 'Bukti Transfer',
            'adminOrders.viewProof': 'Lihat Bukti',
            'adminOrders.noProof': 'Belum upload bukti',
            'adminOrders.saveShipping': 'Simpan Pengiriman',
            'adminOrders.proofModalTitle': 'Bukti Transfer',
            'adminOrders.proofModalTitleId': 'Bukti Transfer {id}',
            'adminOrders.openNewTab': 'Buka di Tab Baru',
            'adminOrders.confirmOrder': 'Konfirmasi Pesanan',
            'adminOrders.statusUpdated': 'Status {id} diubah.',
            'adminOrders.statusUpdateError': 'Gagal mengubah status.',
            'adminOrders.shippingSaved': 'Info pengiriman {id} disimpan.',
            'adminOrders.shippingSaveError': 'Gagal menyimpan info pengiriman.',
            'adminOrders.orderConfirmed': 'Pesanan {id} dikonfirmasi.',
            'adminOrders.orderConfirmError': 'Gagal mengonfirmasi pesanan.',

            // Error 404
            'error404.title': 'Halaman Tidak Ditemukan',
            'error404.subtitle': 'Ups! Sepertinya halaman yang kamu cari sudah dipindahkan, dihapus, atau alamat URL tidak tersedia.',
            'error404.cardTitle': 'Tersesat saat berbelanja?',
            'error404.cardSubtitle': 'Jangan khawatir! Kamu bisa kembali ke beranda barangkita untuk melanjutkan belanja atau kembali ke halaman sebelumnya.',
            'error404.goBack': 'Halaman Sebelumnya'
        },

        en: {
            // Common & Navbar
            'nav.searchPlaceholder': 'Search products...',
            'nav.searchTitle': 'Search',
            'nav.searchClear': 'Clear search',
            'nav.profile': 'Profile',
            'nav.adminPanel': 'Admin Panel',
            'nav.cart': 'Cart',
            'nav.viewOrders': 'View Orders',
            'nav.langSwitchTitle': 'English (Click to switch to Bahasa Indonesia)',
            'common.loading': 'Loading...',
            'common.loadingData': 'Loading data...',
            'common.loadingProducts': 'Loading products...',
            'common.viewDetail': 'View Detail',
            'common.product': 'Product',
            'common.productNotFound': 'Product not found',
            'common.cancel': 'Cancel',
            'common.save': 'Save',
            'common.saving': 'Saving...',
            'common.delete': 'Delete',
            'common.edit': 'Edit',
            'common.close': 'Close',
            'common.reset': 'Reset',
            'common.total': 'Total',
            'common.subtotal': 'Subtotal',
            'common.status': 'Status',
            'common.connectionError': 'Connection failed.',
            'common.connectionErrorRetry': 'Connection failed. Please try again.',
            'common.sessionExpired': 'Your session has expired. Please login again.',
            'common.sessionInvalid': 'Invalid session, please login again.',
            'common.footerRights': '© 2026 Barang Kita. All rights reserved.',
            'common.aboutUs': 'About Us',
            'common.backToHome': 'Back to Home',
            'common.notSet': 'Not set yet',
            'common.user': 'User',
            'common.by': 'by',

            // Home
            'home.pageTitle': 'BarangKita - Easy Shopping',
            'home.heroTitle': 'Welcome to<br>barangkita',
            'home.heroSubtitle': 'Easy Shopping, Friendly Prices, Quality Goods',
            'home.emptyItems': 'No items yet :(',
            'home.loadError': 'Failed to load products. Please try again later.',
            'home.searchResultsCount': 'Showing {count} products for "{keyword}"',
            'home.searchNoResults': 'No products matched "{keyword}"',
            'home.searchNoResultsHint': 'Try a shorter or more general keyword, or check your spelling.',
            'home.showAllProducts': 'Show All Products',

            // Item Detail
            'detail.pageTitle': 'Product Detail - BarangKita',
            'detail.descLabel': 'Product Description',
            'detail.noDesc': 'No description available.',
            'detail.addToCart': 'Add to Cart',
            'detail.otherProducts': 'Other Products',
            'detail.notFound': 'Product not found.',
            'detail.noOtherProducts': 'No other products.',
            'detail.loadOtherError': 'Failed to load other products.',
            'detail.addedToCart': 'Product added to cart!',
            'detail.alreadyInCart': 'Product is already in your cart!',
            'detail.alreadyInCartBtn': 'Already in Cart',
            'detail.addToCartError': 'Failed to add to cart.',

            // Cart
            'cart.pageTitle': 'Cart - BarangKita',
            'cart.loading': 'Loading cart...',
            'cart.loadError': 'Failed to load cart.',
            'cart.emptyText': 'Your cart is still empty!',
            'cart.startShopping': 'Start Shopping',
            'cart.qtyLabel': 'Quantity: {qty}',
            'cart.unitPrice': 'Unit Price',
            'cart.selectAll': 'Select All ({count})',
            'cart.totalItems': 'Total ({count} items)',
            'cart.checkout': 'Checkout',
            'cart.itemDeleted': 'Item removed from cart',
            'cart.deleteError': 'Failed to remove item',
            'cart.selectFirst': 'Please select an item first',

            // Checkout
            'checkout.pageTitle': 'Checkout - BarangKita',
            'checkout.loading': 'Loading checkout data...',
            'checkout.loadCartError': 'Failed to load cart data',
            'checkout.shippingAddress': 'Shipping Address',
            'checkout.addressNotSet': 'Address not set yet',
            'checkout.addressEmptyPrompt': 'Address not set yet. Please update your profile.',
            'checkout.qty': 'Qty: {qty}',
            'checkout.unitPrice': 'Unit Price',
            'checkout.shippingOptionsTitle': 'Shipping Options (from Bandung)',
            'checkout.shippingOptionsSub': 'Rates are calculated real-time via RajaOngkir based on destination city/district ({weight} kg)',
            'checkout.destPlaceholder': 'Search destination city, district, or postal code...',
            'checkout.searchDestBtn': 'Search Destination',
            'checkout.enterDestNotice': 'Enter destination city/district to view shipping rates from Bandung.',
            'checkout.minCharsToast': 'Please enter at least 2 characters for city/district.',
            'checkout.searchingRegion': 'Searching regions...',
            'checkout.searchDestError': 'Failed to search shipping destination.',
            'checkout.regionNotFound': 'Region not found. Try a city name or postal code.',
            'checkout.searchConnError': 'Connection failed while searching destination.',
            'checkout.calculatingShipping': 'Calculating shipping cost from Bandung...',
            'checkout.calcError': 'Failed to calculate shipping cost.',
            'checkout.destDetected': 'Detected destination: {label}',
            'checkout.noCouriers': 'No courier services available for this region. Try searching another city/district.',
            'checkout.shippingServerError': 'Failed to reach shipping server. Please try again.',
            'checkout.rateLimitEndpoint': 'Too many shipping lookup requests. Please wait a moment and try again.',
            'checkout.rateLimitBurst': 'You are searching for new destinations too frequently. Please wait a few minutes and try again.',
            'checkout.rateLimitUserDaily': 'Your daily limit for new shipping destination lookups has been reached. Previously cached cities still work, or try again tomorrow.',
            'checkout.rateLimitGlobalDaily': 'The daily quota for new shipping lookups is currently full. Please try again tomorrow or choose a major city.',
            'checkout.estPrefix': 'Est.',
            'checkout.paymentSummary': 'Payment Summary',
            'checkout.productSubtotal': 'Product Subtotal',
            'checkout.shippingSubtotal': 'Shipping Subtotal',
            'checkout.totalPayment': 'Total Payment',
            'checkout.backToCart': 'Back to Cart',
            'checkout.confirmPayment': 'Confirm Payment',
            'checkout.selectShippingFirst': 'Please select a shipping option first.',
            'checkout.processing': 'Processing...',
            'checkout.orderFailed': 'Failed to process order. Please try again.',

            // Final Checkout (Payment)
            'payment.pageTitle': 'Payment - BarangKita',
            'payment.totalBill': 'Total Payment',
            'payment.orderBadge': 'Order #{id}',
            'payment.instruction': 'Please transfer the exact amount above to one of the bank accounts below.<br><strong>Click a card to copy the account number.</strong>',
            'payment.accountHolderPrefix': 'Acc.',
            'payment.uploadTitle': 'Upload Payment Proof',
            'payment.uploadSubtitle': 'After making the transfer, upload a photo or screenshot of your transfer receipt so admin can verify your order promptly.',
            'payment.chooseImage': 'Choose Proof Image',
            'payment.changeImage': 'Change Proof Image',
            'payment.sendProof': 'Submit Payment Proof',
            'payment.uploading': 'Uploading...',
            'payment.sent': 'Submitted',
            'payment.alreadyUploaded': 'Payment proof uploaded. Waiting for admin verification.',
            'payment.uploadSuccessStatus': 'Payment proof uploaded successfully! Waiting for admin verification.',
            'payment.uploadSuccessToast': 'Payment proof uploaded successfully!',
            'payment.uploadFailed': 'Failed to upload payment proof.',
            'payment.uploadConnError': 'Connection failed while uploading payment proof.',
            'payment.viewOrderHistory': 'View Order History',
            'payment.copiedToast': 'Account number copied to clipboard!',
            'payment.copyError': 'Failed to copy account number.',

            // Login & Register
            'login.pageTitle': 'BarangKita - Login',
            'login.title': 'Login',
            'login.emailPlaceholder': 'Email',
            'login.passwordPlaceholder': 'Password',
            'login.loginBtn': 'LOGIN',
            'login.registerTitle': 'Registration',
            'login.fullNamePlaceholder': 'Full Name',
            'login.registerBtn': 'REGISTER',
            'login.welcomeBack': 'Welcome back to',
            'login.noAccount': "Don't have an account?",
            'login.hiWelcome': 'Hi, Welcome to',
            'login.haveAccount': 'Already have an account?',
            'login.fillAllFields': 'Please fill in all fields.',
            'login.invalidCreds': 'Invalid email or password.',
            'login.serverConnError': 'Connection error. Is the server running?',
            'login.registeredSuccess': 'Registered! Please login.',
            'login.registerFailed': 'Registration failed.',
            'login.pwReqLength': 'Min. 8 characters',
            'login.pwReqUpper': 'Uppercase (A-Z)',
            'login.pwReqLower': 'Lowercase (a-z)',
            'login.pwReqDigit': 'Number (0-9)',
            'login.pwReqSpecial': 'Special char (!@#$%)',
            'login.pwReqNoSpace': 'No spaces',
            'login.pwWeak': 'Password does not meet all security requirements.',
            'login.pwTooLong': 'Password must be at most 72 characters.',
            'login.pwStrengthWeak': 'Weak',
            'login.pwStrengthMedium': 'Fair',
            'login.pwStrengthStrong': 'Strong',
            'login.tooManyLoginAttempts': 'Too many login attempts. Please wait {seconds} seconds.',
            'login.tooManyRegisterAttempts': 'Too many registration attempts. Please wait {seconds} seconds.',

            // Profile
            'profile.pageTitle': 'My Profile - BarangKita',
            'profile.loading': 'Loading profile...',
            'profile.phone': 'Phone Number',
            'profile.address': 'Address',
            'profile.orderHistory': 'Order History',
            'profile.editProfile': 'Edit Profile',
            'profile.logout': 'Logout',
            'profile.loggedOut': 'Successfully logged out!',

            // Edit Profile
            'editProfile.pageTitle': 'Edit Profile - BarangKita',
            'editProfile.changePhoto': 'Change photo',
            'editProfile.fullName': 'Full Name',
            'editProfile.username': 'Username',
            'editProfile.enterDataPlaceholder': 'Enter details',
            'editProfile.phone': 'Phone Number',
            'editProfile.address': 'Address',
            'editProfile.addressPlaceholder': 'Enter full address...',
            'editProfile.saveProfile': 'Save Profile',
            'editProfile.changePasswordTitle': 'Change Password',
            'editProfile.oldPassword': 'Current Password',
            'editProfile.oldPasswordPlaceholder': 'Enter current password',
            'editProfile.newPassword': 'New Password',
            'editProfile.newPasswordPlaceholder': 'Enter new password',
            'editProfile.confirmPassword': 'Confirm New Password',
            'editProfile.confirmPasswordPlaceholder': 'Repeat new password',
            'editProfile.saveNewPassword': 'Save New Password',
            'editProfile.usernameRequired': 'Username is required!',
            'editProfile.fullNameRequired': 'Full name is required!',
            'editProfile.savedSuccess': 'Profile saved successfully!',
            'editProfile.saveError': 'Failed to save profile.',
            'editProfile.fillAllPassword': 'Please fill in all password fields!',
            'editProfile.passwordMismatch': 'New password and confirmation do not match!',
            'editProfile.passwordChanged': 'Password changed successfully!',
            'editProfile.passwordChangeError': 'Failed to change password.',
            'editProfile.networkError': 'Network connection failed.',

            // Order History
            'orders.pageTitle': 'Order History - BarangKita',
            'orders.loading': 'Loading order history...',
            'orders.loadError': 'Failed to load order history.',
            'orders.empty': "You don't have any order history yet.",
            'orders.defaultItemName': 'BarangKita Order',
            'orders.statusConfirmed': 'Completed',
            'orders.statusCancelled': 'Cancelled',
            'orders.statusPending': 'Pending',
            'orders.backToList': 'Back to Order History',
            'orders.orderDetail': 'Order Detail',
            'orders.orderDate': 'Order Date: {date}',
            'orders.sectionProduct': 'PRODUCTS',
            'orders.sectionShipping': 'SHIPPING',
            'orders.sectionPrice': 'PRICE BREAKDOWN',
            'orders.sectionProof': 'PAYMENT PROOF',
            'orders.itemDetailNotFound': 'Item details not found.',
            'orders.addressNotFilled': 'Address not provided',
            'orders.shippingAddress': 'Shipping Address',
            'orders.courier': 'Courier',
            'orders.courierNotSet': 'Not specified yet',
            'orders.trackingNumber': 'Tracking Number',
            'orders.trackingNotAvailable': 'Not available yet',
            'orders.subtotalQty': 'Subtotal ({count} items)',
            'orders.shippingCost': 'Shipping Cost',
            'orders.totalPayment': 'Total Payment',
            'orders.clickToZoom': 'Click to enlarge',
            'orders.proofVerified': 'Payment has been verified by admin.',
            'orders.proofWaiting': 'Payment proof uploaded. Waiting for admin verification.',
            'orders.viewFullImage': 'View Full Image',
            'orders.replaceProof': 'Replace Payment Proof',
            'orders.proofNotUploadedPending': "You haven't uploaded payment proof for this order yet.",
            'orders.proofNotUploadedOther': 'No payment proof uploaded.',
            'orders.uploadProofBtn': 'Upload Payment Proof',
            'orders.viewBankAccounts': 'View Bank Accounts',
            'orders.proofUploadSuccess': 'Payment proof uploaded successfully!',
            'orders.proofUploadError': 'Failed to upload payment proof.',
            'orders.proofUploadConnError': 'Connection failed while uploading.',

            // Tentang Kami (About Us)
            'about.pageTitle': 'About Us - BarangKita',
            'about.heading': 'About Us',
            'about.subtitle': 'Meet the team behind <span class="brand-text">barangkita</span> — a trusted online shopping platform<br>built by Indonesian students.',

            // Admin Dashboard
            'adminDash.pageTitle': 'Admin Dashboard - BarangKita',
            'adminDash.inventoryTitle': 'Product Inventory',
            'adminDash.totalProducts': '{count} total products in database',
            'adminDash.addNewProduct': '+ Add New Product',
            'adminDash.emptyProducts': 'No products yet. Add your first product!',
            'adminDash.loadError': 'Failed to load products.',
            'adminDash.soldOut': 'SOLD OUT',
            'adminDash.modalAddTitle': 'Add New Product',
            'adminDash.modalEditTitle': 'Edit Product',
            'adminDash.fieldName': 'Product Name',
            'adminDash.fieldNamePlaceholder': 'Enter product name',
            'adminDash.fieldPrice': 'Price (Rp)',
            'adminDash.fieldPricePlaceholder': 'Example: 150000',
            'adminDash.fieldStock': 'Product Stock',
            'adminDash.fieldStockPlaceholder': 'Example: 10',
            'adminDash.fieldDesc': 'Description',
            'adminDash.fieldDescPlaceholder': 'Product description...',
            'adminDash.fieldImage': 'Upload Product Image (Optional)',
            'adminDash.fieldImageHint': 'If left empty, the existing image (when editing) will remain unchanged.',
            'adminDash.cropTitle': 'Adjust Image Crop (1:1)',
            'adminDash.cropSub': 'Drag image to reposition, use slider or scroll to zoom',
            'adminDash.zoom': 'Zoom',
            'adminDash.previewLabel': 'Product Card Preview',
            'adminDash.noImage': 'No image yet',
            'adminDash.previewHint': 'How the card will appear on the homepage',
            'adminDash.deleteTitle': 'Delete Product?',
            'adminDash.deleteConfirmDefault': 'Are you sure you want to delete this product? This action cannot be undone.',
            'adminDash.deleteConfirmNamed': 'Are you sure you want to delete "{name}"? This action cannot be undone.',
            'adminDash.yesDelete': 'Yes, Delete',
            'adminDash.requiredFields': 'Name, price, and stock are required!',
            'adminDash.updatedToast': 'Product updated successfully!',
            'adminDash.addedToast': 'Product added successfully!',
            'adminDash.saveError': 'Failed to save product.',
            'adminDash.deletedToast': 'Product deleted successfully!',
            'adminDash.deleteError': 'Failed to delete product.',

            // Admin Orders
            'adminOrders.pageTitle': 'Order Management - BarangKita',
            'adminOrders.allOrders': 'All Orders',
            'adminOrders.totalOrders': '{count} total orders',
            'adminOrders.loadingOrders': 'Loading orders...',
            'adminOrders.emptyOrders': 'No orders yet.',
            'adminOrders.loadError': 'Failed to load orders.',
            'adminOrders.colId': 'ID',
            'adminOrders.colCustomer': 'Customer',
            'adminOrders.colProduct': 'Products',
            'adminOrders.colDate': 'Date',
            'adminOrders.colTotal': 'Total',
            'adminOrders.colStatus': 'Status',
            'adminOrders.colCourier': 'Courier',
            'adminOrders.courierPlaceholder': 'Example: JNE Express, J&T, SiCepat...',
            'adminOrders.colTracking': 'Tracking Number',
            'adminOrders.trackingPlaceholder': 'Enter tracking number...',
            'adminOrders.colProof': 'Payment Proof',
            'adminOrders.viewProof': 'View Proof',
            'adminOrders.noProof': 'No proof uploaded',
            'adminOrders.saveShipping': 'Save Shipping',
            'adminOrders.proofModalTitle': 'Payment Proof',
            'adminOrders.proofModalTitleId': 'Payment Proof {id}',
            'adminOrders.openNewTab': 'Open in New Tab',
            'adminOrders.confirmOrder': 'Confirm Order',
            'adminOrders.statusUpdated': 'Status for {id} updated.',
            'adminOrders.statusUpdateError': 'Failed to update status.',
            'adminOrders.shippingSaved': 'Shipping info for {id} saved.',
            'adminOrders.shippingSaveError': 'Failed to save shipping info.',
            'adminOrders.orderConfirmed': 'Order {id} confirmed.',
            'adminOrders.orderConfirmError': 'Failed to confirm order.',

            // Error 404
            'error404.title': 'Page Not Found',
            'error404.subtitle': "Oops! The page you're looking for may have been moved, deleted, or the URL might not exist.",
            'error404.cardTitle': 'Lost while shopping?',
            'error404.cardSubtitle': "Don't worry! You can head back to the barangkita homepage to keep shopping or return to the previous page.",
            'error404.goBack': 'Go Back'
        }
    };

    function getLang() {
        const saved = localStorage.getItem(STORAGE_KEY);
        return saved === 'en' ? 'en' : 'id';
    }

    function t(key, params) {
        const lang = getLang();
        const dict = translations[lang] || translations.id;
        let str = dict[key] !== undefined ? dict[key] : (translations.id[key] !== undefined ? translations.id[key] : key);
        if (params) {
            Object.keys(params).forEach(k => {
                str = str.replace(new RegExp('\\{' + k + '\\}', 'g'), params[k]);
            });
        }
        return str;
    }

    function formatDate(dateStr) {
        if (!dateStr) return '-';
        const date = new Date(dateStr);
        if (isNaN(date.getTime())) return '-';
        const monthsId = ['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'];
        const monthsEn = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
        const months = getLang() === 'en' ? monthsEn : monthsId;
        return `${date.getDate()} ${months[date.getMonth()]} ${date.getFullYear()}`;
    }

    function injectStyles() {
        if (document.getElementById('bk-i18n-styles')) return;
        const style = document.createElement('style');
        style.id = 'bk-i18n-styles';
        style.textContent = `
            .lang-toggle-btn {
                background: #ffffff;
                border: 1.5px solid #e0dbd0;
                border-radius: 8px;
                padding: 4px 5px;
                cursor: pointer;
                display: inline-flex;
                align-items: center;
                justify-content: center;
                transition: border-color 0.2s, transform 0.15s, box-shadow 0.2s;
                flex-shrink: 0;
                line-height: 0;
            }
            .lang-toggle-btn:hover {
                border-color: #1A5FCC;
                box-shadow: 0 2px 8px rgba(26, 95, 204, 0.16);
                transform: translateY(-1px);
            }
            .lang-toggle-btn:active {
                transform: scale(0.95);
            }
            .lang-toggle-btn svg {
                display: block;
                border-radius: 3px;
                box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.12);
            }
            .lang-toggle-floating {
                position: fixed;
                top: 20px;
                right: 24px;
                z-index: 200;
                box-shadow: 0 4px 14px rgba(0, 0, 0, 0.12);
                padding: 5px 6px;
            }
        `;
        document.head.appendChild(style);
    }

    function updateToggleButton(btn) {
        if (!btn) return;
        const lang = getLang();
        btn.innerHTML = lang === 'en' ? UK_FLAG_SVG : ID_FLAG_SVG;
        const label = t('nav.langSwitchTitle');
        btn.title = label;
        btn.setAttribute('aria-label', label);
    }

    function ensureLangToggleButton() {
        let btn = document.getElementById('langToggleBtn');
        if (!btn) {
            const navIcons = document.querySelector('.navbar .nav-icons');
            if (navIcons) {
                btn = document.createElement('button');
                btn.id = 'langToggleBtn';
                btn.type = 'button';
                btn.className = 'lang-toggle-btn';
                btn.addEventListener('click', toggleLang);
                navIcons.appendChild(btn);
            }
        } else if (!btn.dataset.i18nBound) {
            btn.addEventListener('click', toggleLang);
            btn.dataset.i18nBound = '1';
        }
        updateToggleButton(btn);
    }

    function applyTranslations(root) {
        const scope = root || document;
        const lang = getLang();
        document.documentElement.lang = lang;
        document.title = 'barangkita';

        scope.querySelectorAll('[data-i18n]').forEach(el => {
            if (el.tagName === 'TITLE') return;
            const key = el.getAttribute('data-i18n');
            if (!key) return;
            const translated = t(key);
            const front = el.querySelector(':scope > .bk-btn-front');
            const hover = el.querySelector(':scope > .bk-btn-hover');
            if (front && hover) {
                front.textContent = translated;
                hover.textContent = translated;
            } else {
                el.textContent = translated;
            }
        });

        scope.querySelectorAll('[data-i18n-html]').forEach(el => {
            const key = el.getAttribute('data-i18n-html');
            if (key) el.innerHTML = t(key);
        });

        scope.querySelectorAll('[data-i18n-placeholder]').forEach(el => {
            const key = el.getAttribute('data-i18n-placeholder');
            if (key) el.placeholder = t(key);
        });

        scope.querySelectorAll('[data-i18n-title]').forEach(el => {
            const key = el.getAttribute('data-i18n-title');
            if (key) el.title = t(key);
        });

        scope.querySelectorAll('[data-i18n-aria-label]').forEach(el => {
            const key = el.getAttribute('data-i18n-aria-label');
            if (key) el.setAttribute('aria-label', t(key));
        });

        updateToggleButton(document.getElementById('langToggleBtn'));
    }

    function setLang(lang) {
        const normalized = lang === 'en' ? 'en' : 'id';
        localStorage.setItem(STORAGE_KEY, normalized);
        applyTranslations(document);
        window.dispatchEvent(new CustomEvent('languageChanged', { detail: { lang: normalized } }));
    }

    function toggleLang() {
        setLang(getLang() === 'en' ? 'id' : 'en');
    }

    injectStyles();
    document.documentElement.lang = getLang();

    window.I18n = {
        getLang,
        setLang,
        toggleLang,
        t,
        formatDate,
        applyTranslations,
        ensureLangToggleButton
    };
    window.t = t;

    document.addEventListener('DOMContentLoaded', function () {
        ensureLangToggleButton();
        applyTranslations(document);
    });
})();
