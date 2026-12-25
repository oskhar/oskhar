# Panduan Instalasi Portable Neovim (Windows)

Panduan ini menjelaskan cara memasang konfigurasi Neovim portable ini di
laptop Windows (misalnya laptop bank dengan pengamanan ketat yang memblokir
clone Git dari internet).

## File yang dibutuhkan

- `oskhar-nvim-portable-config.zip` — berisi portable Neovim + plugin + konfigurasi ini.
- `oskhar-nvim-config.zip` — hanya konfigurasi (memerlukan internet untuk bootstrap lazy.nvim).

## Cara memasang

1. Unduh `oskhar-nvim-portable-config.zip` dari folder ini (atau dari `~/Github/oskhar`).
2. Pilih folder yang bisa ditulis, mis. `C:\Users\muhamad.mubarok\Desktop\nvim-portable`.
3. Ekstrak zip, mis. dengan Windows Explorer atau `Expand-Archive`.
4. Jalankan `bootstrap-packages.cmd` sekali. Langkah ini perlu internet
   hanya untuk memasang tool Windows via Mason dan parser Treesitter.
5. Setelah `bootstrap-packages.cmd` selesai, jalankan `nvim-portable.cmd`.

## Lokasi konfigurasi

Konfigurasi Neovim saya berada di:

```text
<folder yang diekstrak>\nvim-portable-win64\portable\config\nvim
```

`nvim-portable.cmd` sudah mengatur `XDG_CONFIG_HOME`, `XDG_DATA_HOME`,
`XDG_STATE_HOME`, `XDG_CACHE_HOME`, `JAVA_HOME` (jdk-21.0.2) dan
`MAVEN_HOME` (apache-maven-3.8.4) secara otomatis.

## Catatan

- Bundle ini sudah termasuk lazy.nvim dan seluruh plugin Lua, jadi tidak
  perlu koneksi internet untuk memuat konfigurasi.
- Jika laptop Anda memblokir SSL seperti yang terjadi, zip portable ini
  tidak memerlukan clone Git sama sekali.
- Untuk memasang ulang di folder lain, cukup ekstrak zip lagi ke folder baru
  dan jalankan `bootstrap-packages.cmd` lalu `nvim-portable.cmd`.
- File `oskhar-nvim-config.zip` tetap tersedia untuk konfigurasi murni
  tanpa plugin ter-bundle (memerlukan internet saat pertama kali).
