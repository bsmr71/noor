<!DOCTYPE html>
<html lang="id">

<head>
    <meta charset="utf-8" />
    <meta content="width=device-width, initial-scale=1.0" name="viewport" />
    <title>Unduh Aplikasi Noor v{{ $release['version'] }} — Islamic Super App</title>
    <meta name="description" content="Unduh aplikasi Android resmi Noor Islamic Super App: Jadwal Sholat Kemenag RI, Adzan Offline, Al-Qur'an Tajwid Warna & Tafsir, Kiblat Presisi, dan Dzikir." />

    <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:opsz,wght,FILL,GRAD@20..48,100..700,0..1,-50..200" rel="stylesheet" />
    <link href="https://fonts.googleapis.com/css2?family=Noto+Serif:wght@600;700&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap" rel="stylesheet" />
    <script src="https://cdn.tailwindcss.com"></script>
    <script>
        tailwind.config = {
            theme: {
                extend: {
                    colors: {
                        primary: "#002721",
                        "primary-container": "#0f3e36",
                        secondary: "#fe932c",
                    },
                    fontFamily: {
                        sans: ["'Plus Jakarta Sans'", "sans-serif"],
                        serif: ["'Noto Serif'", "serif"],
                    }
                }
            }
        };
    </script>
</head>

<body class="bg-gradient-to-br from-[#002721] via-[#09352c] to-[#001814] min-h-screen text-white antialiased font-sans relative overflow-x-hidden">
    <div class="fixed -top-40 -left-40 w-96 h-96 rounded-full bg-emerald-400/10 blur-3xl pointer-events-none"></div>
    <div class="fixed -bottom-40 -right-40 w-96 h-96 rounded-full bg-amber-400/10 blur-3xl pointer-events-none"></div>

    <!-- Navbar -->
    <header class="max-w-5xl mx-auto px-5 py-6 flex items-center justify-between relative z-10">
        <div class="flex items-center gap-3">
            <div class="w-11 h-11 rounded-2xl bg-gradient-to-br from-amber-400 to-[#fe932c] text-[#002721] flex items-center justify-center shadow-lg shadow-amber-500/20">
                <span class="material-symbols-outlined text-[26px]">mosque</span>
            </div>
            <div>
                <span class="font-serif text-xl font-bold tracking-tight block leading-none">Noor</span>
                <span class="text-[11px] text-emerald-200/80">Islamic Super App</span>
            </div>
        </div>
        <a href="{{ route('login') }}" class="text-xs font-semibold text-emerald-100/80 hover:text-white transition-colors px-3 py-2 rounded-xl border border-white/15 hover:bg-white/10">
            Admin Console
        </a>
    </header>

    <!-- Main Hero -->
    <main class="max-w-4xl mx-auto px-5 pt-4 pb-16 relative z-10">
        @if(session('error'))
            <div class="mb-6 p-4 rounded-2xl bg-rose-500/20 border border-rose-400/40 text-rose-100 text-sm flex items-center gap-3">
                <span class="material-symbols-outlined text-rose-300">error</span>
                <span>{{ session('error') }}</span>
            </div>
        @endif

        <div class="rounded-3xl bg-white/95 text-[#191c1c] p-7 sm:p-10 shadow-[0_25px_70px_-15px_rgba(0,0,0,0.55)] border border-white/20">
            <div class="flex flex-col md:flex-row md:items-center justify-between gap-6 pb-7 border-b border-gray-200">
                <div class="space-y-2">
                    <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold">
                        <span class="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
                        Rilis Resmi Terbaru • v{{ $release['version'] }} (Build {{ $release['version_code'] }})
                    </div>
                    <h1 class="font-serif text-2xl sm:text-3xl font-extrabold text-primary tracking-tight">
                        Unduh Aplikasi Noor untuk Android
                    </h1>
                    <p class="text-sm text-gray-600 max-w-xl leading-relaxed">
                        Teman ibadah harian yang akurat, ringan, dan bebas gangguan — dilengkapi jadwal sholat standar Kemenag RI, alarm adzan persisten, Al-Qur'an tajwid warna & tafsir offline, arah kiblat, dan dzikir.
                    </p>
                </div>

                <div class="shrink-0 flex flex-col items-stretch sm:items-end gap-2">
                    <a href="{{ route('download.apk') }}"
                        class="inline-flex items-center justify-center gap-2.5 px-6 py-4 rounded-2xl bg-primary hover:bg-primary-container text-white font-bold text-sm shadow-xl shadow-emerald-950/25 transition-all">
                        <span class="material-symbols-outlined text-[22px] text-secondary">download</span>
                        <span>Unduh APK (v{{ $release['version'] }})</span>
                    </a>
                    <div class="text-[11px] text-gray-500 flex items-center justify-center sm:justify-end gap-3">
                        @if($release['file_size_mb'])
                            <span>Ukuran: <strong>{{ $release['file_size_mb'] }} MB</strong></span>
                            <span>•</span>
                        @endif
                        <span>Diperbarui: <strong>{{ $release['release_date'] }}</strong></span>
                        <span>•</span>
                        <span>{{ number_format($release['download_count']) }} unduhan</span>
                    </div>
                </div>
            </div>

            <!-- Feature Highlights -->
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 py-7 border-b border-gray-200">
                <div class="p-4 rounded-2xl bg-[#f4f7f6] border border-emerald-900/5">
                    <span class="material-symbols-outlined text-primary text-[24px]">notifications_active</span>
                    <h3 class="font-bold text-sm text-primary mt-2">Adzan Persisten & Offline</h3>
                    <p class="text-xs text-gray-600 mt-1">13 pilihan muadzin murni tanpa iklan, tetap berbunyi meski HP terkunci.</p>
                </div>
                <div class="p-4 rounded-2xl bg-[#f4f7f6] border border-emerald-900/5">
                    <span class="material-symbols-outlined text-primary text-[24px]">menu_book</span>
                    <h3 class="font-bold text-sm text-primary mt-2">Al-Qur'an Tajwid & Tafsir</h3>
                    <p class="text-xs text-gray-600 mt-1">Teks Arab Utsmani, warna hukum tajwid, riwayat baca terakhir, dan tafsir Kemenag.</p>
                </div>
                <div class="p-4 rounded-2xl bg-[#f4f7f6] border border-emerald-900/5">
                    <span class="material-symbols-outlined text-primary text-[24px]">explore</span>
                    <h3 class="font-bold text-sm text-primary mt-2">Jadwal Kemenag & Kiblat</h3>
                    <p class="text-xs text-gray-600 mt-1">Akurat hingga per menit sesuai Bimas Islam Kemenag RI untuk 514 kota.</p>
                </div>
            </div>

            <!-- Changelog & Install Guide -->
            <div class="grid grid-cols-1 md:grid-cols-2 gap-6 pt-7">
                <div>
                    <h2 class="text-sm font-bold text-primary flex items-center gap-2 mb-3">
                        <span class="material-symbols-outlined text-[18px] text-amber-600">new_releases</span>
                        Catatan Pembaruan (v{{ $release['version'] }})
                    </h2>
                    <div class="p-4 rounded-2xl bg-[#f8faf9] border border-gray-200 text-xs text-gray-700 leading-relaxed whitespace-pre-line">{{ $release['changelog'] }}</div>
                </div>

                <div>
                    <h2 class="text-sm font-bold text-primary flex items-center gap-2 mb-3">
                        <span class="material-symbols-outlined text-[18px] text-emerald-700">android</span>
                        Cara Instalasi di HP Android
                    </h2>
                    <ol class="p-4 rounded-2xl bg-[#f8faf9] border border-gray-200 text-xs text-gray-700 space-y-2 list-decimal list-inside leading-relaxed">
                        <li>Ketuk tombol <strong>Unduh APK</strong> di atas dan tunggu unduhan selesai.</li>
                        <li>Buka file <code>Noor-v{{ $release['version'] }}.apk</code> dari notifikasi atau folder <em>Download</em>.</li>
                        <li>Jika diminta izin, aktifkan <strong>Izinkan dari sumber ini (Unknown Sources)</strong>.</li>
                        <li>Ketuk <strong>Install / Update</strong>. Data & bookmark lama Anda tetap aman.</li>
                    </ol>
                </div>
            </div>
        </div>

        <p class="text-center text-xs text-emerald-200/60 mt-8">
            &copy; 2026 Noor Islamic Super App • Serene Sanctuary Ecosystem
        </p>
    </main>
</body>

</html>
