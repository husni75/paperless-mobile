# Paperless Mobile 📱

An advanced, premium native Android client for managing, scanning, and organizing digital documents seamlessly integrated with your **Paperless-ngx** server.

---

## ✨ Features

### 1. Dashboard & Premium Quick Actions
- **Online/Offline Connection Status**: A live status indicator checks connection health to the Paperless server.
- **Dynamic Greeting**: Welcomes the authenticated user by username.
- **Document Statistics**: Real-time counters showing Total Documents, Inbox Documents, and Upload Queue count.
- **Quick Tag Filters**: Horizontal scrolling row of the top tags, complete with their custom hex color representations.
- **Quick Actions Panel**: Direct entry points for scanning documents, importing from the photo library, and uploading PDF files.

### 2. Pre-Scan Metadata Entry ("Snap. Done.")
- Dedicated metadata pre-fill form screen before scanner activation:
  - **Document Title**: Automatic formatted timestamping (`Scan from dd/MM/yyyy HH:mm`) with manual overwrite support.
  - **Correspondent Selector**: Load from database cache with single-selection dialog.
  - **Tags Selector**: Multiselect list dialog rendering selections as stylized primary-colored chips with individual clear buttons.
- Launches device camera to capture the document, auto-injects all user-inputted metadata, and registers it to the queue.

### 3. Object & Metadata Management
- Full, real-time CRUD (Create, Read, Update, Delete) management for:
  - **Tags** (with hex color selector and inbox status toggles)
  - **Correspondents**
  - **Document Types**
  - **Storage Paths**
  - **Custom Fields**
  - **Mail Accounts**
  - **Mail Rules**
  - **Workflows**

### 4. Trash Bin (Tempat Sampah)
- View all soft-deleted documents in the Trash list.
- Supports bulk recovery/restore or permanent deletion (Django-softdelete compatible).
- Bulk "Empty Trash" function to clear all soft-deleted items permanently.

### 5. Diagnostics & System Status
- Live System Status diagnostics page displaying details from `/api/status/`:
  - Server OS and installation type details.
  - Live disk space storage graphs (Free vs. Used space).
  - Database status indicators.
  - Queue statuses (Redis, Celery, Classifier, Index, and Sanity Check).

### 6. Security & WAF Compatibility
- **Local Credentials Encryption**: Auth credentials and server URLs are protected locally.
- **Biometric Login**: Fingerprint lock support to secure the application.
- **Global Custom User-Agent**: Outgoing network traffic includes a global `User-Agent: PaperlessMobile/1.0.0 (Android; Mobile)` header to prevent blocks by firewalls or Cloudflare WAF protections.

### 7. Multilingual Support
- Fully localized in **Indonesian (Bahasa Indonesia)** and **English**.

### 8. Offline Mode Cache
- Local SQLite caching powered by **Room Database** allows browsing documents and metadata on the go even without active internet connection.

---

## 🛠️ Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material 3 Design Guidelines)
- **Networking**: Retrofit 2 & OkHttp
- **Local Database**: Room DB (SQLite)
- **Asynchronous / Reactive**: Kotlin Coroutines & Flow
- **Navigation**: Jetpack Navigation 3 API

---

## 🚀 Setup & Build Instructions

### Prerequisites
- Java Development Kit (JDK) 17 or higher
- Android SDK installed

### Build Command
Compile the application debug build and package the APK using the Gradle wrapper:
```bash
./gradlew assembleDebug
```
The output debug APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk`

### Deployment
To install directly to a connected Android emulator or physical USB device:
```bash
./gradlew installDebug
```
