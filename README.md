# MARFIN VIP Android

Project Android sederhana untuk mengontrol script firewall MARFIN VIP melalui root (`su`).

## Build
Push project ini ke repository GitHub. Buka tab Actions, jalankan workflow **Build MARFIN VIP APK**, lalu unduh artifact `MARFIN-VIP-APK`.

**Penting:** Aplikasi hanya berfungsi pada perangkat yang sudah memiliki root dan memberi izin `su`. Aturan ON memblokir TCP port 80 serta beberapa rentang IP; ini dapat mengganggu koneksi/aplikasi. OFF menghapus aturan yang cocok dengan aturan MARFIN ini.
