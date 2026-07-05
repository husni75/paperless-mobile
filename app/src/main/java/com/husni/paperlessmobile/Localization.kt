package com.husni.paperlessmobile

fun getLocalizedString(key: String, language: String): String {
    val isIndonesian = language == "id"
    return when (key) {
        // App / Navigation
        "dashboard" -> if (isIndonesian) "Dasbor" else "Dashboard"
        "settings" -> if (isIndonesian) "Pengaturan" else "Settings"
        "documents" -> if (isIndonesian) "Dokumen" else "Documents"
        "upload_queue" -> if (isIndonesian) "Antrean Unggah" else "Upload Queue"
        "details" -> if (isIndonesian) "Detail" else "Details"
        
        // Dashboard
        "server_status" -> if (isIndonesian) "Status Server: Terhubung" else "Server Status: Connected"
        "quick_actions" -> if (isIndonesian) "Tindakan Cepat" else "Quick Actions"
        "recent_docs" -> if (isIndonesian) "Dokumen Terbaru" else "Recent Documents"
        "view_all" -> if (isIndonesian) "Lihat Semua" else "View All"
        "no_docs" -> if (isIndonesian) "Dokumen tidak ditemukan" else "No documents found"
        "camera_capture" -> if (isIndonesian) "Kamera" else "Camera"
        "camera_desc" -> if (isIndonesian) "Ambil foto penuh" else "Take full-res photo"
        "gallery_import" -> if (isIndonesian) "Galeri" else "Gallery"
        "gallery_desc" -> if (isIndonesian) "Pilih foto dari galeri" else "Pick photo from gallery"
        "upload_pdf" -> if (isIndonesian) "Unggah Dokumen PDF" else "Upload PDF Document"
        "pdf_desc" -> if (isIndonesian) "Pilih file PDF dari penyimpanan" else "Choose PDF file from storage"
        "total_docs" -> if (isIndonesian) "Total Dok" else "Total Docs"
        "inbox_docs" -> if (isIndonesian) "Dok Kotak Masuk" else "Inbox Docs"
        "scan_added" -> if (isIndonesian) "Scan ditambahkan ke antrean unggah" else "Added scan to upload queue"
        "gallery_added" -> if (isIndonesian) "Gambar ditambahkan ke antrean unggah" else "Added gallery image to upload queue"
        "pdf_added" -> if (isIndonesian) "PDF ditambahkan ke antrean unggah" else "Added PDF to upload queue"
        
        // Document List
        "search_hint" -> if (isIndonesian) "Cari judul atau isi..." else "Search title or content..."
        "search" -> if (isIndonesian) "Cari" else "Search"
        "filter_tag" -> if (isIndonesian) "Filter Tag" else "Filter Tag"
        "filter_corr" -> if (isIndonesian) "Filter Koresponden" else "Filter Correspondent"
        "filter_type" -> if (isIndonesian) "Filter Tipe" else "Filter Type"
        "no_docs_filter" -> if (isIndonesian) "Tidak ada dokumen yang cocok dengan filter" else "No documents matches your filter"
        "sort" -> if (isIndonesian) "Urutan" else "Sort"
        
        // Sorting dropdowns
        "sort_created_desc" -> if (isIndonesian) "Urutan: Dibuat (Terbaru)" else "Sort: Created (Newest)"
        "sort_created_asc" -> if (isIndonesian) "Urutan: Dibuat (Terlama)" else "Sort: Created (Oldest)"
        "sort_added_desc" -> if (isIndonesian) "Urutan: Ditambahkan (Terbaru)" else "Sort: Added (Newest)"
        "sort_title_asc" -> if (isIndonesian) "Urutan: Judul (A-Z)" else "Sort: Title (A-Z)"
        "sort_title_desc" -> if (isIndonesian) "Urutan: Judul (Z-A)" else "Sort: Title (Z-A)"
        
        // Document Detail
        "title" -> if (isIndonesian) "Judul" else "Title"
        "tags" -> if (isIndonesian) "Tag" else "Tags"
        "correspondent" -> if (isIndonesian) "Koresponden" else "Correspondent"
        "document_type" -> if (isIndonesian) "Tipe Dokumen" else "Document Type"
        "storage_path" -> if (isIndonesian) "Jalur Penyimpanan" else "Storage Path"
        "ocr_content" -> if (isIndonesian) "Konten OCR Ekstraksi" else "Extracted OCR Content"
        "delete_doc" -> if (isIndonesian) "Hapus Dokumen" else "Delete Document"
        "delete_confirm_title" -> if (isIndonesian) "Hapus Dokumen?" else "Delete Document?"
        "delete_confirm_desc" -> if (isIndonesian) "Apakah Anda yakin ingin menghapus dokumen ini selamanya? Tindakan ini tidak dapat dibatalkan." else "Are you sure you want to delete this document forever? This cannot be undone."
        "delete" -> if (isIndonesian) "Hapus" else "Delete"
        "cancel" -> if (isIndonesian) "Batal" else "Cancel"
        "preview" -> if (isIndonesian) "Pratinjau" else "Preview"
        "download" -> if (isIndonesian) "Unduh" else "Download"
        "share" -> if (isIndonesian) "Bagikan" else "Share"
        
        // Settings
        "logout" -> if (isIndonesian) "Keluar dari Server" else "Logout from Server"
        "connected_server" -> if (isIndonesian) "Server Terhubung" else "Connected Server"
        "logged_in_as" -> if (isIndonesian) "Masuk sebagai" else "Logged in as"
        "sync_metadata" -> if (isIndonesian) "Sinkronisasi Metadata" else "Sync Metadata"
        "sync_desc" -> if (isIndonesian) "Ambil tag, tipe & jalur terbaru" else "Fetch latest tags, types & paths"
        "sync_now" -> if (isIndonesian) "Sinkronkan Sekarang" else "Sync Now"
        "bypass_ssl" -> if (isIndonesian) "Bypass Validasi SSL" else "Bypass SSL Validation"
        "bypass_desc" -> if (isIndonesian) "Abaikan kesalahan sertifikat self-signed" else "Ignore errors for self-signed certificates"
        "dark_mode" -> if (isIndonesian) "Mode Tema" else "Theme Mode"
        "dark_mode_desc" -> if (isIndonesian) "Atur mode gelap, terang atau ikuti sistem" else "Set dark, light or system default theme"
        "language" -> if (isIndonesian) "Bahasa" else "Language"
        "language_desc" -> if (isIndonesian) "Ubah bahasa aplikasi" else "Change application language"
        "biometric" -> if (isIndonesian) "Login Biometrik" else "Biometric Login"
        "biometric_desc" -> if (isIndonesian) "Gunakan sidik jari untuk mengunci aplikasi" else "Use fingerprint to lock application"
        "app_locked" -> if (isIndonesian) "Aplikasi Terkunci" else "Paperless Mobile is Locked"
        "verify_identity" -> if (isIndonesian) "Verifikasi Identitas" else "Verify Identity"
        "biometric_prompt_subtitle" -> if (isIndonesian) "Konfirmasikan identitas Anda untuk membuka kunci" else "Confirm your identity to unlock Paperless Mobile"
        
        // Metadata Management
        "manage_metadata" -> if (isIndonesian) "Kelola Metadata" else "Manage Metadata"
        "tags_title" -> if (isIndonesian) "Kelola Tag" else "Manage Tags"
        "correspondents_title" -> if (isIndonesian) "Kelola Koresponden" else "Manage Correspondents"
        "document_types_title" -> if (isIndonesian) "Kelola Tipe Dokumen" else "Manage Document Types"
        "storage_paths_title" -> if (isIndonesian) "Kelola Jalur Penyimpanan" else "Manage Storage Paths"
        "metadata_name" -> if (isIndonesian) "Nama" else "Name"
        "metadata_color" -> if (isIndonesian) "Warna (Hex)" else "Color (Hex)"
        "metadata_is_inbox" -> if (isIndonesian) "Set sebagai Kotak Masuk" else "Set as Inbox"
        "metadata_path" -> if (isIndonesian) "Jalur Penyimpanan" else "Storage Path"
        "add_new" -> if (isIndonesian) "Tambah Baru" else "Add New"
        "edit_item" -> if (isIndonesian) "Ubah Item" else "Edit Item"
        "confirm_delete_metadata" -> if (isIndonesian) "Hapus item ini? Tindakan ini dapat mempengaruhi dokumen yang menggunakan item ini." else "Delete this item? This action might affect documents associated with it."
        
        // Trash, Workflows, Email, Custom Fields
        "trash_title" -> if (isIndonesian) "Tempat Sampah" else "Trash Bin"
        "custom_fields_title" -> if (isIndonesian) "Kelola Custom Fields" else "Manage Custom Fields"
        "mail_accounts_title" -> if (isIndonesian) "Kelola Akun Email" else "Manage Mail Accounts"
        "mail_rules_title" -> if (isIndonesian) "Kelola Aturan Email" else "Manage Mail Rules"
        "workflows_title" -> if (isIndonesian) "Kelola Alur Kerja" else "Manage Workflows"
        "restore" -> if (isIndonesian) "Pulihkan" else "Restore"
        "empty_trash" -> if (isIndonesian) "Kosongkan Tempat Sampah" else "Empty Trash"
        "confirm_empty_trash" -> if (isIndonesian) "Apakah Anda yakin ingin mengosongkan semua item di tempat sampah?" else "Are you sure you want to empty all items in the trash?"
        "confirm_delete_permanently" -> if (isIndonesian) "Hapus permanen dokumen ini? Tindakan ini tidak dapat dibatalkan." else "Delete this document permanently? This cannot be undone."
        
        // System Status Translations
        "system_status_title" -> if (isIndonesian) "Status Sistem" else "System Status"
        "server_os" -> if (isIndonesian) "Sistem Operasi Server" else "Server OS"
        "install_type" -> if (isIndonesian) "Tipe Instalasi" else "Install Type"
        "storage" -> if (isIndonesian) "Penyimpanan" else "Storage"
        "database" -> if (isIndonesian) "Database" else "Database"
        "tasks" -> if (isIndonesian) "Tugas Antrian & Status" else "Background Tasks & Status"
        "redis_status" -> if (isIndonesian) "Status Redis" else "Redis Status"
        "celery_status" -> if (isIndonesian) "Status Celery" else "Celery Status"
        "index_status" -> if (isIndonesian) "Status Indeks" else "Index Status"
        "classifier_status" -> if (isIndonesian) "Status Pengklasifikasi" else "Classifier Status"
        "sanity_check_status" -> if (isIndonesian) "Status Pemeriksaan Kesehatan" else "Sanity Check Status"
        "free_space" -> if (isIndonesian) "Tersedia" else "Free"
        "used_space" -> if (isIndonesian) "Terpakai" else "Used"

        // Profile Details
        "profile_title" -> if (isIndonesian) "Profil Saya" else "My Profile"
        "first_name" -> if (isIndonesian) "Nama Depan" else "First Name"
        "last_name" -> if (isIndonesian) "Nama Belakang" else "Last Name"
        "email_addr" -> if (isIndonesian) "Alamat Email" else "Email Address"
        "username" -> if (isIndonesian) "Nama Pengguna" else "Username"
        "mfa_status" -> if (isIndonesian) "Keamanan MFA" else "MFA Security"
        "mfa_enabled" -> if (isIndonesian) "Aktif" else "Enabled"
        "mfa_disabled" -> if (isIndonesian) "Tidak Aktif" else "Disabled"
        "profile_info" -> if (isIndonesian) "Detail Profil" else "Profile Information"

        // Scan Document
        "scan_doc_title" -> if (isIndonesian) "Pindai Dokumen" else "Scan Documents"
        "doc_title_label" -> if (isIndonesian) "Judul Dokumen" else "Document Title"
        "select_correspondent" -> if (isIndonesian) "Pilih Koresponden" else "Select Correspondent"
        "select_tags" -> if (isIndonesian) "Pilih Tag" else "Select Tags"
        "scan_now_btn" -> if (isIndonesian) "Ambil Pindaian" else "Scan Document"

        else -> key
    }
}
