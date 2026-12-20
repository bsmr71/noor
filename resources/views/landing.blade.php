<!DOCTYPE html>
<html lang="id" class="scroll-smooth">

<head>
    <meta charset="utf-8" />
    <meta content="width=device-width, initial-scale=1.0" name="viewport" />
    <title>Noor — Islamic Super App • Jadwal Sholat Kemenag, Adzan Offline & Al-Qur'an Tajwid</title>
    <meta name="description"
        content="Noor adalah aplikasi ibadah harian Muslim terlengkap: Jadwal Sholat akurat standar Kemenag RI, alarm adzan persisten 13 muadzin murni tanpa iklan, Al-Qur'an tajwid warna & tafsir offline, kiblat, dan dzikir." />

    <link rel="preconnect" href="https://fonts.googleapis.com" />
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
    <link
        href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:opsz,wght,FILL,GRAD@20..48,100..700,0..1,-50..200"
        rel="stylesheet" />
    <link
        href="https://fonts.googleapis.com/css2?family=Amiri:wght@400;700&family=Noto+Serif:ital,wght@0,600;0,700;1,500&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap"
        rel="stylesheet" />

    <script src="https://cdn.tailwindcss.com"></script>
    <script>
        tailwind.config = {
            theme: {
                extend: {
                    colors: {
                        primary: "#002721",
                        "primary-mid": "#0a3a32",
                        "primary-soft": "#e8f3f0",
                        accent: "#fe932c",
                        "accent-soft": "#fff4e8",
                        cream: "#f6f8f7",
                    },
                    fontFamily: {
                        sans: ["'Plus Jakarta Sans'", "sans-serif"],
                        serif: ["'Noto Serif'", "serif"],
                        arabic: ["'Amiri'", "serif"],
                    },
                },
            },
        };
    </script>
    <style>
        .islamic-pattern {
            background-image: radial-gradient(rgba(255, 255, 255, 0.08) 1px, transparent 1px);
            background-size: 26px 26px;
        }
        .phone-shadow {
            box-shadow: 0 35px 80px -20px rgba(0, 24, 20, 0.65), 0 0 0 1px rgba(255, 255, 255, 0.12);
        }
    </style>
</head>

<body class="bg-cream text-[#191c1c] antialiased font-sans overflow-x-hidden">
    <!-- Sticky Navigation -->
    <header class="fixed top-0 inset-x-0 z-50 bg-[#002721]/90 backdrop-blur-md border-b border-white/10">
        <div class="max-w-6xl mx-auto px-5 h-16 flex items-center justify-between">
            <a href="{{ route('landing') }}" class="flex items-center gap-2.5 group">
                <div
                    class="w-9 h-9 rounded-xl bg-gradient-to-br from-amber-400 to-accent text-primary flex items-center justify-center shadow-lg shadow-amber-500/20 group-hover:scale-105 transition-transform">
                    <span class="material-symbols-outlined text-[22px]">mosque</span>
                </div>
                <div>
                    <span class="font-serif text-lg font-bold text-white tracking-tight block leading-none">Noor</span>
                    <span class="text-[10px] text-emerald-200/75 font-medium">Islamic Super App</span>
                </div>
            </a>

            <nav class="hidden md:flex items-center gap-7 text-xs font-semibold text-emerald-100/80">
                <a href="#fitur" class="hover:text-white transition-colors">Fitur Utama</a>
                <a href="#keunggulan" class="hover:text-white transition-colors">Keunggulan</a>
                <a href="#rilis" class="hover:text-white transition-colors">Catatan Rilis</a>
                <a href="#faq" class="hover:text-white transition-colors">FAQ</a>
            </nav>

            <div class="flex items-center gap-2.5">
                @auth
                    <a href="{{ route('admin.dashboard') }}"
                        class="hidden sm:inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-100/85 hover:text-white px-3 py-2 rounded-xl border border-white/15 hover:bg-white/10 transition-colors">
                        <span class="material-symbols-outlined text-[16px]">dashboard</span>
                        <span>Console</span>
                    </a>
                @else
                    <a href="{{ route('login') }}"
                        class="hidden sm:inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-100/85 hover:text-white px-3 py-2 rounded-xl border border-white/15 hover:bg-white/10 transition-colors">
                        <span>Admin</span>
                    </a>
                @endauth
                <a href="{{ route('download.apk') }}"
                    class="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-accent hover:bg-amber-400 text-primary font-extrabold text-xs shadow-lg shadow-amber-500/20 transition-all">
                    <span class="material-symbols-outlined text-[17px]">download</span>
                    <span>Unduh APK</span>
                </a>
            </div>
        </div>
    </header>

    <!-- Hero Section -->
    <section
        class="relative pt-28 pb-20 lg:pt-36 lg:pb-28 bg-gradient-to-br from-[#002721] via-[#07362e] to-[#001713] text-white islamic-pattern overflow-hidden">
        <!-- Ambient glows -->
        <div class="absolute -top-32 -left-32 w-[480px] h-[480px] rounded-full bg-emerald-400/10 blur-3xl pointer-events-none"></div>
        <div class="absolute -bottom-32 -right-32 w-[480px] h-[480px] rounded-full bg-amber-400/10 blur-3xl pointer-events-none"></div>

        <div class="max-w-6xl mx-auto px-5 relative z-10">
            <div class="grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
                <!-- Left Copy -->
                <div class="lg:col-span-7 space-y-6">
                    <div
                        class="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/10 border border-white/15 text-emerald-100 text-xs font-semibold backdrop-blur-sm">
                        <span class="w-2 h-2 rounded-full bg-accent animate-pulse"></span>
                        <span>Rilis Terbaru v{{ $release['version'] }} • Standar Bimas Islam Kemenag RI</span>
                    </div>

                    <h1 class="font-serif text-4xl sm:text-5xl lg:text-[54px] font-bold leading-[1.12] tracking-tight">
                        Teman Ibadah Harian yang
                        <span class="text-transparent bg-clip-text bg-gradient-to-r from-amber-300 to-accent">Tenang, Akurat</span>
                        &amp; Sepenuhnya Offline.
                    </h1>

                    <p class="text-sm sm:text-base text-emerald-100/80 max-w-xl leading-relaxed">
                        Nikmati ketenangan beribadah dalam satu aplikasi ringan: jadwal sholat presisi Kemenag RI untuk 514 kota, alarm adzan persisten dengan 13 muadzin murni tanpa iklan, Al-Qur'an tajwid warna &amp; tafsir lengkap, kompas kiblat, hingga dzikir harian.
                    </p>

                    <div class="flex flex-col sm:flex-row items-stretch sm:items-center gap-3 pt-2">
                        <a href="{{ route('download.apk') }}"
                            class="inline-flex items-center justify-center gap-2.5 px-6 py-4 rounded-2xl bg-accent hover:bg-amber-400 text-primary font-extrabold text-sm shadow-2xl shadow-amber-500/25 transition-all">
                            <span class="material-symbols-outlined text-[22px]">android</span>
                            <span>Unduh APK Gratis (v{{ $release['version'] }})</span>
                        </a>
                        <a href="{{ route('download.page') }}"
                            class="inline-flex items-center justify-center gap-2 px-5 py-4 rounded-2xl bg-white/10 hover:bg-white/15 border border-white/15 text-white font-bold text-sm transition-all backdrop-blur-sm">
                            <span class="material-symbols-outlined text-[20px] text-amber-300">info</span>
                            <span>Detail Rilis &amp; Cara Install</span>
                        </a>
                    </div>

                    <!-- Trust Metrics -->
                    <div class="grid grid-cols-3 gap-4 pt-4 max-w-md border-t border-white/10">
                        <div>
                            <p class="text-xl font-extrabold text-white">514+</p>
                            <p class="text-[11px] text-emerald-200/70">Kota Kemenag RI</p>
                        </div>
                        <div>
                            <p class="text-xl font-extrabold text-white">13</p>
                            <p class="text-[11px] text-emerald-200/70">Muadzin Murni</p>
                        </div>
                        <div>
                            <p class="text-xl font-extrabold text-white">{{ number_format(max($release['download_count'], 1)) }}+</p>
                            <p class="text-[11px] text-emerald-200/70">Unduhan APK</p>
                        </div>
                    </div>
                </div>

                <!-- Right Interactive Phone Mockup -->
                <div class="lg:col-span-5 flex justify-center">
                    <div class="relative w-full max-w-[330px]">
                        <!-- Floating Badge Top -->
                        <div
                            class="hidden sm:flex items-center gap-2 px-3.5 py-2 rounded-2xl bg-white text-primary shadow-xl absolute -left-10 top-10 z-20 border border-emerald-900/10">
                            <span class="material-symbols-outlined text-emerald-600 text-[20px]">verified</span>
                            <div class="leading-tight">
                                <p class="text-[11px] font-extrabold">Adzan Anti-Hilang</p>
                                <p class="text-[10px] text-gray-500">Aktif walau layar terkunci</p>
                            </div>
                        </div>

                        <!-- Phone Frame -->
                        <div class="rounded-[40px] bg-[#041f1a] p-3 phone-shadow border-4 border-[#13463d]">
                            <div class="rounded-[30px] bg-[#f7f9f8] text-[#191c1c] overflow-hidden">
                                <!-- Status bar -->
                                <div class="px-5 pt-3 pb-2 flex items-center justify-between text-[11px] font-bold text-primary">
                                    <span id="liveClockMini">14:47</span>
                                    <div class="w-16 h-4 rounded-full bg-[#002721]"></div>
                                    <span class="material-symbols-outlined text-[14px]">signal_cellular_alt</span>
                                </div>

                                <!-- App Header -->
                                <div class="px-4 pb-3 flex items-center justify-between">
                                    <div>
                                        <p class="text-[10px] text-gray-500 font-semibold">Assalamu'alaikum,</p>
                                        <p class="font-serif text-base font-bold text-primary">Sahabat Noor</p>
                                    </div>
                                    <span class="px-2.5 py-1 rounded-full bg-emerald-100 text-emerald-800 text-[10px] font-bold">
                                        📍 Kemenag RI
                                    </span>
                                </div>

                                <!-- Prayer Hero Card inside Mockup -->
                                <div class="mx-3 mb-3 rounded-2xl bg-gradient-to-br from-[#002721] to-[#0c3f36] p-4 text-white">
                                    <div class="flex items-center justify-between text-[10px] text-emerald-200/80 mb-2">
                                        <span class="inline-flex items-center gap-1 font-bold text-amber-300">
                                            <span class="w-1.5 h-1.5 rounded-full bg-amber-400"></span>
                                            MENUJU SHOLAT
                                        </span>
                                        <span>WIB • Presisi</span>
                                    </div>

                                    <div class="flex items-end justify-between mb-3">
                                        <div>
                                            <p class="font-serif text-2xl font-bold leading-none">Maghrib</p>
                                            <p class="text-[11px] text-amber-300 font-semibold mt-1">Waktu Masuk: 17:50 WIB</p>
                                        </div>
                                        <div class="text-right px-2.5 py-1.5 rounded-xl bg-white/10 border border-amber-400/30">
                                            <p class="text-[9px] text-emerald-200 uppercase">Kiblat</p>
                                            <p class="text-xs font-extrabold text-amber-300">295.2°</p>
                                        </div>
                                    </div>

                                    <!-- 5 Prayer Pills -->
                                    <div class="grid grid-cols-5 gap-1 text-center text-[10px]">
                                        <div class="rounded-lg bg-white/10 py-1.5">
                                            <p class="text-emerald-200/80 text-[8px]">Subuh</p>
                                            <p class="font-bold">04:07</p>
                                        </div>
                                        <div class="rounded-lg bg-white/10 py-1.5">
                                            <p class="text-emerald-200/80 text-[8px]">Dzuhur</p>
                                            <p class="font-bold">11:40</p>
                                        </div>
                                        <div class="rounded-lg bg-white/10 py-1.5">
                                            <p class="text-emerald-200/80 text-[8px]">Ashar</p>
                                            <p class="font-bold">14:57</p>
                                        </div>
                                        <div class="rounded-lg bg-accent text-primary py-1.5 font-extrabold">
                                            <p class="text-[8px]">Maghrib</p>
                                            <p>17:50</p>
                                        </div>
                                        <div class="rounded-lg bg-white/10 py-1.5">
                                            <p class="text-emerald-200/80 text-[8px]">Isya</p>
                                            <p class="font-bold">19:02</p>
                                        </div>
                                    </div>
                                </div>

                                <!-- Mini Quran Tajweed Preview -->
                                <div class="mx-3 mb-4 p-3 rounded-2xl bg-white border border-gray-200/80">
                                    <div class="flex items-center justify-between mb-1">
                                        <span class="text-[10px] font-bold text-primary">Al-Qur'an • Tajwid Warna</span>
                                        <span class="px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 text-[9px] font-bold">Offline ✓</span>
                                    </div>
                                    <p class="font-arabic text-right text-lg text-primary leading-loose" dir="rtl">
                                        بِسْمِ <span class="text-emerald-600">اللَّهِ</span> الرَّحْمٰنِ <span class="text-amber-600">الرَّحِيْمِ</span>
                                    </p>
                                    <p class="text-[10px] text-gray-500 mt-1">Dengan nama Allah Yang Maha Pengasih lagi Maha Penyayang.</p>
                                </div>
                            </div>
                        </div>

                        <!-- Floating Badge Bottom -->
                        <div
                            class="hidden sm:flex items-center gap-2 px-3.5 py-2 rounded-2xl bg-white text-primary shadow-xl absolute -right-8 bottom-8 z-20 border border-emerald-900/10">
                            <span class="material-symbols-outlined text-accent text-[20px]">graphic_eq</span>
                            <div class="leading-tight">
                                <p class="text-[11px] font-extrabold">Adzan Muzammil</p>
                                <p class="text-[10px] text-gray-500">Murni 128kbps • Offline</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </section>

    <!-- Features Bento Grid -->
    <section id="fitur" class="py-20 max-w-6xl mx-auto px-5">
        <div class="text-center max-w-2xl mx-auto mb-14">
            <span class="text-xs font-extrabold uppercase tracking-widest text-emerald-700">Ekosistem Ibadah Lengkap</span>
            <h2 class="font-serif text-3xl sm:text-4xl font-bold text-primary mt-2">
                Semua Kebutuhan Ibadah dalam Satu Aplikasi
            </h2>
            <p class="text-sm text-gray-600 mt-3 leading-relaxed">
                Dirancang khusus untuk kenyamanan jamaah Indonesia dengan standar perhitungan resmi dan performa ringan di segala perangkat Android.
            </p>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            <!-- Card 1 -->
            <div class="p-6 rounded-3xl bg-white border border-gray-200/80 shadow-xs hover:shadow-lg hover:-translate-y-0.5 transition-all">
                <div class="w-12 h-12 rounded-2xl bg-primary-soft text-primary flex items-center justify-center mb-4">
                    <span class="material-symbols-outlined text-[26px]">schedule</span>
                </div>
                <h3 class="font-serif text-lg font-bold text-primary">Jadwal Sholat Kemenag RI</h3>
                <p class="text-xs text-gray-600 mt-2 leading-relaxed">
                    Sinkronisasi otomatis GPS &amp; perhitungan hisab Bimas Islam Kemenag RI (Ihtiyath presisi) untuk 514 kota &amp; kabupaten di seluruh Indonesia — akurat hingga per menitnya.
                </p>
            </div>

            <!-- Card 2 -->
            <div class="p-6 rounded-3xl bg-white border border-gray-200/80 shadow-xs hover:shadow-lg hover:-translate-y-0.5 transition-all">
                <div class="w-12 h-12 rounded-2xl bg-accent-soft text-amber-700 flex items-center justify-center mb-4">
                    <span class="material-symbols-outlined text-[26px]">notifications_active</span>
                </div>
                <h3 class="font-serif text-lg font-bold text-primary">Alarm Adzan Persisten &amp; 13 Muadzin</h3>
                <p class="text-xs text-gray-600 mt-2 leading-relaxed">
                    Berjalan dengan Foreground Service &amp; AlarmManager anti-Doze. Pilih 13 muadzin (Muzammil, Salim Bahanan, Ali Ahmed Mulla, Al-Aqsha) tanpa intro iklan, atur mode per sholat &amp; pengingat pra-adzan.
                </p>
            </div>

            <!-- Card 3 -->
            <div class="p-6 rounded-3xl bg-white border border-gray-200/80 shadow-xs hover:shadow-lg hover:-translate-y-0.5 transition-all">
                <div class="w-12 h-12 rounded-2xl bg-primary-soft text-primary flex items-center justify-center mb-4">
                    <span class="material-symbols-outlined text-[26px]">menu_book</span>
                </div>
                <h3 class="font-serif text-lg font-bold text-primary">Al-Qur'an Tajwid Warna &amp; Tafsir</h3>
                <p class="text-xs text-gray-600 mt-2 leading-relaxed">
                    114 Surah lengkap dengan penanda warna hukum tajwid, riwayat terakhir membaca, bookmark ayat, tafsir resmi Kemenag, serta murottal 8 Qori internasional yang bisa diunduh offline.
                </p>
            </div>

            <!-- Card 4 -->
            <div class="p-6 rounded-3xl bg-white border border-gray-200/80 shadow-xs hover:shadow-lg hover:-translate-y-0.5 transition-all">
                <div class="w-12 h-12 rounded-2xl bg-accent-soft text-amber-700 flex items-center justify-center mb-4">
                    <span class="material-symbols-outlined text-[26px]">explore</span>
                </div>
                <h3 class="font-serif text-lg font-bold text-primary">Kompas Kiblat Presisi</h3>
                <p class="text-xs text-gray-600 mt-2 leading-relaxed">
                    Menunjukkan arah Ka'bah secara real-time menggunakan sensor kompas &amp; GPS perangkat Anda, lengkap dengan derajat sudut dan jarak kilometer ke Masjidil Haram.
                </p>
            </div>

            <!-- Card 5 -->
            <div class="p-6 rounded-3xl bg-white border border-gray-200/80 shadow-xs hover:shadow-lg hover:-translate-y-0.5 transition-all">
                <div class="w-12 h-12 rounded-2xl bg-primary-soft text-primary flex items-center justify-center mb-4">
                    <span class="material-symbols-outlined text-[26px]">all_inclusive</span>
                </div>
                <h3 class="font-serif text-lg font-bold text-primary">Dzikir Pagi Petang &amp; Tasbih</h3>
                <p class="text-xs text-gray-600 mt-2 leading-relaxed">
                    Kumpulan dzikir pagi-petang shahih, doa harian, dan penghitung tasbih digital dengan umpan balik getar halus untuk menjaga rutinitas dzikir Anda.
                </p>
            </div>

            <!-- Card 6 -->
            <div class="p-6 rounded-3xl bg-white border border-gray-200/80 shadow-xs hover:shadow-lg hover:-translate-y-0.5 transition-all">
                <div class="w-12 h-12 rounded-2xl bg-accent-soft text-amber-700 flex items-center justify-center mb-4">
                    <span class="material-symbols-outlined text-[26px]">volunteer_activism</span>
                </div>
                <h3 class="font-serif text-lg font-bold text-primary">Zakat, Wakaf &amp; Katalog Syariah</h3>
                <p class="text-xs text-gray-600 mt-2 leading-relaxed">
                    Hitung zakat maal &amp; penghasilan dengan mudah, tunaikan wakaf Al-Qur'an &amp; sedekah subuh, serta jelajahi katalog layanan umrah &amp; produk islami terverifikasi.
                </p>
            </div>
        </div>
    </section>

    <!-- Why Noor Section -->
    <section id="keunggulan" class="py-16 bg-white border-y border-gray-200/80">
        <div class="max-w-6xl mx-auto px-5">
            <div class="grid grid-cols-1 lg:grid-cols-12 gap-10 items-center">
                <div class="lg:col-span-5 space-y-4">
                    <span class="text-xs font-extrabold uppercase tracking-widest text-amber-700">Dirancang untuk Keandalan</span>
                    <h2 class="font-serif text-3xl font-bold text-primary leading-tight">
                        Kenapa Jamaah Memilih Noor?
                    </h2>
                    <p class="text-sm text-gray-600 leading-relaxed">
                        Kami membangun Noor dari nol secara native untuk mengatasi masalah klasik aplikasi sholat: jadwal meleset, notifikasi hilang di HP Android, dan audio adzan yang terpotong iklan.
                    </p>
                    <a href="{{ route('download.apk') }}"
                        class="inline-flex items-center gap-2 px-5 py-3 rounded-xl bg-primary hover:bg-primary-mid text-white font-bold text-xs transition-colors">
                        <span class="material-symbols-outlined text-[18px] text-accent">download</span>
                        <span>Coba Noor Sekarang</span>
                    </a>
                </div>

                <div class="lg:col-span-7 grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div class="p-5 rounded-2xl bg-cream border border-gray-200/80">
                        <span class="material-symbols-outlined text-emerald-700 text-[24px]">cloud_off</span>
                        <h3 class="font-bold text-sm text-primary mt-2">100% Bisa Offline</h3>
                        <p class="text-xs text-gray-600 mt-1 leading-relaxed">Jadwal sholat, Al-Qur'an, tafsir, dan suara adzan yang sudah diunduh tetap berjalan normal tanpa kuota internet.</p>
                    </div>
                    <div class="p-5 rounded-2xl bg-cream border border-gray-200/80">
                        <span class="material-symbols-outlined text-amber-600 text-[24px]">volume_off</span>
                        <h3 class="font-bold text-sm text-primary mt-2">Hormati Mode Silent / Masjid</h3>
                        <p class="text-xs text-gray-600 mt-1 leading-relaxed">Secara cerdas mengikuti mode Dering/Getar HP agar tidak berbunyi mendadak saat rapat atau di dalam masjid.</p>
                    </div>
                    <div class="p-5 rounded-2xl bg-cream border border-gray-200/80">
                        <span class="material-symbols-outlined text-emerald-700 text-[24px]">tune</span>
                        <h3 class="font-bold text-sm text-primary mt-2">Wizard Kesehatan Notifikasi</h3>
                        <p class="text-xs text-gray-600 mt-1 leading-relaxed">Dilengkapi pintasan langsung izin Baterai, Exact Alarm, &amp; Autostart Xiaomi/Oppo/Vivo plus tombol Tes Alarm 10 Detik.</p>
                    </div>
                    <div class="p-5 rounded-2xl bg-cream border border-gray-200/80">
                        <span class="material-symbols-outlined text-amber-600 text-[24px]">system_update</span>
                        <h3 class="font-bold text-sm text-primary mt-2">Notifikasi Update Otomatis</h3>
                        <p class="text-xs text-gray-600 mt-1 leading-relaxed">Aplikasi langsung memberi tahu setiap kali versi baru rilis lengkap dengan catatan pembaruan dan tautan unduhan resmi.</p>
                    </div>
                </div>
            </div>
        </div>
    </section>

    <!-- Release & Changelog Section -->
    <section id="rilis" class="py-20 max-w-5xl mx-auto px-5">
        <div class="rounded-3xl bg-gradient-to-br from-[#002721] to-[#0a3a32] text-white p-8 sm:p-10 shadow-2xl relative overflow-hidden">
            <div class="grid grid-cols-1 md:grid-cols-12 gap-8 items-center relative z-10">
                <div class="md:col-span-7 space-y-3">
                    <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/10 text-amber-300 text-[11px] font-bold">
                        <span class="material-symbols-outlined text-[14px]">new_releases</span>
                        Rilis Terbaru • {{ $release['release_date'] }}
                    </span>
                    <h2 class="font-serif text-2xl sm:text-3xl font-bold">
                        Noor Android v{{ $release['version'] }} (Build {{ $release['version_code'] }})
                    </h2>
                    <div class="text-xs sm:text-sm text-emerald-100/85 leading-relaxed whitespace-pre-line bg-white/5 border border-white/10 rounded-2xl p-4">{{ $release['changelog'] }}</div>
                </div>

                <div class="md:col-span-5 flex flex-col gap-3">
                    <a href="{{ route('download.apk') }}"
                        class="w-full py-4 px-6 rounded-2xl bg-accent hover:bg-amber-400 text-primary font-extrabold text-sm shadow-xl flex items-center justify-center gap-2 transition-all">
                        <span class="material-symbols-outlined text-[22px]">download</span>
                        <span>Unduh APK Sekarang</span>
                    </a>
                    <a href="{{ route('download.page') }}"
                        class="w-full py-3.5 px-6 rounded-2xl bg-white/10 hover:bg-white/15 border border-white/15 text-white font-semibold text-xs flex items-center justify-center gap-2 transition-all">
                        <span class="material-symbols-outlined text-[18px]">menu_book</span>
                        <span>Panduan Instalasi Android</span>
                    </a>
                    <p class="text-[11px] text-emerald-200/70 text-center">
                        Android 7.0+ (API 24)
                        @if($release['file_size_mb'])
                            • {{ $release['file_size_mb'] }} MB
                        @endif
                        • Gratis
                    </p>
                </div>
            </div>
        </div>
    </section>

    <!-- FAQ Section -->
    <section id="faq" class="pb-20 max-w-3xl mx-auto px-5">
        <div class="text-center mb-10">
            <span class="text-xs font-extrabold uppercase tracking-widest text-emerald-700">Pertanyaan Umum</span>
            <h2 class="font-serif text-2xl sm:text-3xl font-bold text-primary mt-2">Sering Ditanyakan</h2>
        </div>

        <div class="space-y-3">
            <details class="group rounded-2xl bg-white border border-gray-200 p-5 cursor-pointer" open>
                <summary class="flex items-center justify-between font-bold text-sm text-primary list-none">
                    <span>Apakah aplikasi Noor gratis dan bisa digunakan tanpa login?</span>
                    <span class="material-symbols-outlined text-gray-400 group-open:rotate-180 transition-transform">expand_more</span>
                </summary>
                <p class="text-xs text-gray-600 mt-3 leading-relaxed">
                    Ya, 100% gratis! Anda bisa langsung memakai seluruh fitur ibadah utama (jadwal sholat, adzan, Al-Qur'an, kiblat, dzikir) menggunakan <strong>Mode Tamu</strong> tanpa wajib mendaftar akun.
                </p>
            </details>

            <details class="group rounded-2xl bg-white border border-gray-200 p-5 cursor-pointer">
                <summary class="flex items-center justify-between font-bold text-sm text-primary list-none">
                    <span>Kenapa notifikasi adzan kadang berhenti di HP Xiaomi / Oppo / Vivo?</span>
                    <span class="material-symbols-outlined text-gray-400 group-open:rotate-180 transition-transform">expand_more</span>
                </summary>
                <p class="text-xs text-gray-600 mt-3 leading-relaxed">
                    Beberapa HP menerapkan penghemat baterai agresif. Cukup buka menu <strong>Profil → Setelan → Cek Kesehatan Notifikasi Android</strong> di dalam aplikasi Noor, lalu aktifkan <em>Bebas Pembatasan Baterai</em> &amp; <em>Autostart</em>. Anda bisa langsung mengujinya lewat tombol <strong>Tes Alarm 10 Detik</strong>.
                </p>
            </details>

            <details class="group rounded-2xl bg-white border border-gray-200 p-5 cursor-pointer">
                <summary class="flex items-center justify-between font-bold text-sm text-primary list-none">
                    <span>Apakah data bookmark &amp; riwayat baca Al-Qur'an hilang saat update APK?</span>
                    <span class="material-symbols-outlined text-gray-400 group-open:rotate-180 transition-transform">expand_more</span>
                </summary>
                <p class="text-xs text-gray-600 mt-3 leading-relaxed">
                    Tidak hilang. Cukup install file APK versi terbaru menimpa versi lama (tanpa uninstall terlebih dahulu), maka seluruh riwayat baca, bookmark, dan audio adzan offline Anda tetap tersimpan utuh.
                </p>
            </details>
        </div>
    </section>

    <!-- Footer -->
    <footer class="bg-[#002721] text-emerald-100/75 border-t border-white/10">
        <div class="max-w-6xl mx-auto px-5 py-10 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs">
            <div class="flex items-center gap-2.5">
                <div class="w-8 h-8 rounded-lg bg-accent text-primary flex items-center justify-center">
                    <span class="material-symbols-outlined text-[18px]">mosque</span>
                </div>
                <span class="font-serif font-bold text-white text-sm">Noor Islamic Super App</span>
            </div>
            <div class="flex items-center gap-5">
                <a href="{{ route('download.page') }}" class="hover:text-white transition-colors">Unduh APK</a>
                <a href="{{ route('login') }}" class="hover:text-white transition-colors">Admin Console</a>
                <a href="#fitur" class="hover:text-white transition-colors">Fitur</a>
            </div>
            <p class="text-emerald-200/50">&copy; {{ date('Y') }} Noor Ecosystem. Seluruh hak cipta dilindungi.</p>
        </div>
    </footer>

    <script>
        (function updateMiniClock() {
            const el = document.getElementById('liveClockMini');
            if (!el) return;
            const now = new Date();
            el.textContent =
                String(now.getHours()).padStart(2, '0') + ':' + String(now.getMinutes()).padStart(2, '0');
            setTimeout(updateMiniClock, 15000);
        })();
    </script>
</body>

</html>
