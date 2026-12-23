import React, { useState, useEffect, useMemo, useRef } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  Dimensions,
  Modal,
} from 'react-native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import * as Haptics from 'expo-haptics';
import * as Location from 'expo-location';
import { Magnetometer } from 'expo-sensors';
import { Colors } from '../theme/colors';
import { getHijriDate, getIndonesianDayDate } from '../utils/prayerCalculator';
import { getKemenagPrayerSchedule } from '../services/prayerService';

const { width } = Dimensions.get('window');

export default function QiblaScreen({ currentCity, onOpenCityModal, onOpenCalendarModal, isDarkMode = false }) {
  const [dayTab, setDayTab] = useState('hari-ini');
  const [dayTimings, setDayTimings] = useState(currentCity?.timings);
  const [daySource, setDaySource] = useState('Resmi Kemenag RI (Bimas Islam)');
  const [heading, setHeading] = useState(0);
  const [headingAccuracy, setHeadingAccuracy] = useState(3);
  const [isTrueNorth, setIsTrueNorth] = useState(false);
  const [isSensorActive, setIsSensorActive] = useState(false);
  const [isCalibrationModalVisible, setIsCalibrationModalVisible] = useState(false);
  const smoothedHeadingRef = useRef(null);
  const lastAlignedRef = useRef(false);

  const targetDate = useMemo(() => {
    const d = new Date();
    if (dayTab === 'kemarin') d.setDate(d.getDate() - 1);
    if (dayTab === 'besok') d.setDate(d.getDate() + 1);
    return d;
  }, [dayTab]);

  const targetHijri = useMemo(() => getHijriDate(targetDate), [targetDate]);
  const targetDayInfo = useMemo(() => getIndonesianDayDate(targetDate), [targetDate]);
  const isFriday = targetDate.getDay() === 5;
  const qiblaAngle = Number(currentCity?.qiblaAngle || 295.2);

  // Shortest-path low-pass filter so compass dial rotates smoothly across 359° <-> 0°
  const applySmoothedHeading = (rawDeg) => {
    if (typeof rawDeg !== 'number' || Number.isNaN(rawDeg)) return;
    const normalized = ((rawDeg % 360) + 360) % 360;
    if (smoothedHeadingRef.current === null) {
      smoothedHeadingRef.current = normalized;
      setHeading(normalized);
      return;
    }
    const prev = smoothedHeadingRef.current;
    const delta = ((normalized - prev + 540) % 360) - 180;
    const next = ((prev + delta * 0.25) % 360 + 360) % 360;
    smoothedHeadingRef.current = next;
    setHeading(next);
  };

  // Listen to fused True North tilt-compensated heading via expo-location, fallback to corrected Magnetometer
  useEffect(() => {
    let isMounted = true;
    let headingSub = null;
    let magSub = null;

    const startCompass = async () => {
      try {
        const perm = await Location.getForegroundPermissionsAsync();
        if (perm.status !== 'granted') {
          await Location.requestForegroundPermissionsAsync();
        }
        headingSub = await Location.watchHeadingAsync((headingData) => {
          if (!isMounted) return;
          setIsSensorActive(true);
          const hasTrueNorth = typeof headingData.trueHeading === 'number' && headingData.trueHeading >= 0;
          const deg = hasTrueNorth ? headingData.trueHeading : headingData.magHeading;
          setIsTrueNorth(hasTrueNorth);
          if (typeof headingData.accuracy === 'number') {
            setHeadingAccuracy(headingData.accuracy);
          }
          applySmoothedHeading(deg);
        });
        return;
      } catch (e) {
        // Fallback to corrected magnetometer if watchHeadingAsync is unavailable
      }

      try {
        const available = await Magnetometer.isAvailableAsync();
        if (available && isMounted) {
          setIsSensorActive(true);
          setIsTrueNorth(false);
          Magnetometer.setUpdateInterval(80);
          magSub = Magnetometer.addListener((data) => {
            if (!isMounted) return;
            // Portrait device azimuth: atan2(-x, y) normalized to 0..360 (0 = North, 90 = East, 270 = West)
            const angle = Math.atan2(-data.x, data.y) * (180 / Math.PI);
            const compassAngle = (angle + 360) % 360;
            applySmoothedHeading(compassAngle);
          });
        }
      } catch (err) {}
    };

    startCompass();

    return () => {
      isMounted = false;
      headingSub && headingSub.remove();
      magSub && magSub.remove();
    };
  }, []);

  // Fetch or calculate schedule
  useEffect(() => {
    let isMounted = true;
    if (dayTab === 'hari-ini' && currentCity?.timings) {
      setDayTimings(currentCity.timings);
    } else {
      getKemenagPrayerSchedule(currentCity, targetDate).then(({ timings, source }) => {
        if (isMounted && timings) {
          setDayTimings(timings);
          setDaySource(source);
        }
      });
    }
    return () => { isMounted = false; };
  }, [dayTab, currentCity, targetDate]);

  // Signed delta: positive = turn right (clockwise), negative = turn left (counter-clockwise)
  const signedDelta = ((qiblaAngle - heading + 540) % 360) - 180;
  const diffAngle = Math.abs(signedDelta);
  const isAligned = isSensorActive && diffAngle <= 3.5;

  useEffect(() => {
    if (isAligned && !lastAlignedRef.current) {
      lastAlignedRef.current = true;
      try {
        Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
      } catch (e) {}
    } else if (!isAligned) {
      lastAlignedRef.current = false;
    }
  }, [isAligned]);

  const timings = dayTimings || currentCity?.timings || {};

  const prayerRows = [
    { key: 'imsak', name: 'Imsak', time: timings.imsak || '03:59', sub: 'Batas Santap Sahur', icon: 'moon-waning-crescent' },
    { key: 'subuh', name: 'Subuh', time: timings.subuh || '04:09', sub: 'Sholat Subuh & Qobliyah', icon: 'weather-sunset-up' },
    { key: 'terbit', name: 'Terbit', time: timings.terbit || '05:24', sub: 'Akhir Waktu Subuh (Syuruq)', icon: 'weather-sunset' },
    { key: 'dhuha', name: 'Dhuha', time: timings.dhuha || '05:51', sub: 'Awal Sholat Sunnah Dhuha', icon: 'weather-sunny' },
    {
      key: 'dzuhur',
      name: isFriday ? "Jum'at" : "Dzuhur",
      time: timings.dzuhur || '11:40',
      sub: isFriday ? "Sholat Jum'at Berjamaah & Khutbah" : "Matahari Tergelincir (Zawal)",
      icon: isFriday ? 'mosque' : 'weather-sunny-alert',
      highlight: true,
    },
    { key: 'ashar', name: 'Ashar', time: timings.ashar || '14:54', sub: 'Waktu Bayangan Matahari', icon: 'weather-partly-cloudy' },
    { key: 'maghrib', name: 'Maghrib', time: timings.maghrib || '17:49', sub: 'Terbenam Matahari & Buka Puasa', icon: 'weather-sunset-down' },
    { key: 'isya', name: 'Isya & Tarawih', time: timings.isya || '19:00', sub: 'Hilang Syafaq Merah', icon: 'weather-night' },
  ];

  return (
    <ScrollView style={[styles.container, { backgroundColor: 'transparent' }]} showsVerticalScrollIndicator={false} contentContainerStyle={styles.content}>
      {/* Top Location Bar */}
      <View
        style={[
          styles.locationCard,
          isDarkMode && {
            backgroundColor: 'rgba(14, 31, 37, 0.74)',
            borderColor: 'rgba(167, 243, 208, 0.2)',
          },
        ]}
      >
        <View style={styles.locIcon}>
          <Ionicons name="location-sharp" size={20} color={Colors.primary} />
        </View>
        <View style={{ flex: 1, marginRight: 8 }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
            <Text style={styles.locCity}>{currentCity?.locationDetail || currentCity?.name || 'Jakarta'}</Text>
            <View style={styles.provinceBadge}>
              <Text style={styles.provinceText}>{currentCity?.isGpsAuto ? '📍 GPS Akurat' : (currentCity?.province || 'DKI Jakarta')}</Text>
            </View>
          </View>
          <Text style={styles.locCoords}>
            {Math.abs(currentCity?.lat || currentCity?.latitude || 6.2088).toFixed(4)}° {(currentCity?.lat || currentCity?.latitude) < 0 ? 'LS' : 'LU'},{' '}
            {Math.abs(currentCity?.lon || currentCity?.longitude || 106.8456).toFixed(4)}° {(currentCity?.lon || currentCity?.longitude) < 0 ? 'BB' : 'BT'}
          </Text>
        </View>
        <TouchableOpacity style={styles.changeCityBtn} onPress={onOpenCityModal}>
          <Text style={styles.changeCityText}>Ubah</Text>
        </TouchableOpacity>
      </View>

      {/* Compass Dial Card */}
      <View
        style={[
          styles.compassCard,
          isDarkMode && {
            backgroundColor: 'rgba(14, 31, 37, 0.76)',
            borderColor: 'rgba(167, 243, 208, 0.22)',
          },
        ]}
      >
        {/* Top Sensor & Calibration Row */}
        <View style={styles.compassTopMeta}>
          <View style={styles.sensorStatusPill}>
            <View
              style={[
                styles.sensorDot,
                {
                  backgroundColor: !isSensorActive
                    ? '#94a3b8'
                    : headingAccuracy <= 1
                      ? '#f59e0b'
                      : '#059669',
                },
              ]}
            />
            <Text style={styles.sensorStatusText}>
              {!isSensorActive
                ? 'Menyiapkan Sensor...'
                : isTrueNorth
                  ? 'True North Aktif'
                  : 'Kompas Magnetik'}
            </Text>
          </View>

          <TouchableOpacity
            style={styles.calibrateBtn}
            onPress={() => setIsCalibrationModalVisible(true)}
            activeOpacity={0.75}
          >
            <MaterialCommunityIcons name="infinity" size={14} color={Colors.primary} />
            <Text style={styles.calibrateBtnText}>Kalibrasi</Text>
          </TouchableOpacity>
        </View>

        {/* Fixed Top Phone Pointer */}
        <View style={[styles.topPhoneMarker, isAligned && { backgroundColor: '#059669' }]} />

        <View style={styles.compassOuter}>
          {/* Compass Rose Ring */}
          <View style={[styles.compassDial, isAligned && styles.compassDialAligned, { transform: [{ rotate: `-${heading.toFixed(1)}deg` }] }]}>
            {/* North marker */}
            <Text style={styles.cardinalN}>U</Text>
            <Text style={styles.cardinalE}>T</Text>
            <Text style={styles.cardinalS}>S</Text>
            <Text style={styles.cardinalB}>B</Text>

            {/* Ka'bah pointer vector */}
            <View style={[styles.needleLine, { transform: [{ rotate: `${qiblaAngle}deg` }] }]}>
              <View style={[styles.kabahNeedleBadge, isAligned && { backgroundColor: '#059669' }]}>
                <MaterialCommunityIcons name="mosque" size={16} color="#ffffff" />
              </View>
            </View>
          </View>

          {/* Center Hub */}
          <View style={[styles.centerHub, isAligned && { borderColor: '#059669', borderWidth: 2 }]}>
            <MaterialCommunityIcons
              name={isAligned ? 'check-decagram' : 'navigation'}
              size={22}
              color={isAligned ? '#059669' : Colors.secondary}
            />
            <Text style={styles.bearingText}>{qiblaAngle.toFixed(1)}°</Text>
            <Text style={styles.bearingSub}>Hadap HP: {Math.round(heading)}°</Text>
            <Text style={styles.distanceText}>
              {currentCity?.distanceKm ? `${currentCity.distanceKm.toLocaleString('id-ID')} km Ka'bah` : "7.920 km Ka'bah"}
            </Text>
          </View>
        </View>

        {/* Action alignment badge */}
        <View style={[styles.actionBanner, isAligned && styles.actionBannerAligned]}>
          <MaterialCommunityIcons
            name={isAligned ? 'check-circle' : signedDelta > 0 ? 'rotate-right' : 'rotate-left'}
            size={16}
            color="#ffffff"
            style={{ marginRight: 6 }}
          />
          <Text style={styles.actionBannerText}>
            {isAligned
              ? 'Tepat Menghadap Kiblat!'
              : !isSensorActive
                ? `Arah Kiblat ${qiblaAngle.toFixed(1)}° (${currentCity?.fromWest || 'Barat Laut'})`
                : `Putar ${signedDelta > 0 ? 'Kanan' : 'Kiri'} ${Math.round(diffAngle)}° menuju Kiblat`}
          </Text>
        </View>

        {headingAccuracy <= 1 && isSensorActive && (
          <TouchableOpacity
            style={styles.lowAccuracyWarning}
            onPress={() => setIsCalibrationModalVisible(true)}
            activeOpacity={0.8}
          >
            <Ionicons name="warning-outline" size={14} color="#b45309" />
            <Text style={styles.lowAccuracyText}>
              Gangguan magnet terdeteksi. Ketuk untuk kalibrasi angka 8.
            </Text>
          </TouchableOpacity>
        )}

        <Text style={styles.kemenagNote}>
          Hisab Arah Kiblat Kemenag RI (BHR) • Sensor True North Terkompensasi
        </Text>
      </View>

      {/* Modal Panduan Kalibrasi Kompas Angka 8 */}
      <Modal
        visible={isCalibrationModalVisible}
        transparent={true}
        animationType="fade"
        onRequestClose={() => setIsCalibrationModalVisible(false)}
      >
        <View style={styles.calibBackdrop}>
          <View style={styles.calibCard}>
            <View style={styles.calibIconWrap}>
              <MaterialCommunityIcons name="infinity" size={40} color="#059669" />
            </View>
            <Text style={styles.calibTitle}>Kalibrasi Kompas (Gerakan Angka 8)</Text>
            <Text style={styles.calibDesc}>
              Agar arah kiblat 100% presisi, jauhkan ponsel dari casing magnet, speaker, atau benda logam, lalu gerakkan ponsel membentuk pola angka 8 di udara sebanyak 3 kali.
            </Text>
            <View style={styles.calibTipsBox}>
              <Text style={styles.calibTipItem}>• Pastikan posisi ponsel datar sejajar tanah</Text>
              <Text style={styles.calibTipItem}>• Aktifkan GPS untuk koreksi True North otomatis</Text>
              <Text style={styles.calibTipItem}>• Arahkan puncak atas HP ke ikon Ka'bah</Text>
            </View>
            <TouchableOpacity
              style={styles.calibCloseBtn}
              onPress={() => setIsCalibrationModalVisible(false)}
              activeOpacity={0.85}
            >
              <Text style={styles.calibCloseBtnText}>Mengerti & Selesai</Text>
            </TouchableOpacity>
          </View>
        </View>
      </Modal>

      {/* Jadwal Sholat Section */}
      <View style={styles.timetableSection}>
        {/* Header & Segmented Day Control */}
        <View style={styles.dayControlRow}>
          <TouchableOpacity
            onPress={onOpenCalendarModal}
            activeOpacity={0.7}
          >
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4 }}>
              <Text style={styles.timetableTitle}>Jadwal Sholat</Text>
              <MaterialCommunityIcons name="calendar-month" size={15} color={Colors.secondary} />
            </View>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 2 }}>
              <Text style={styles.timetableHijri}>{targetHijri} • {targetDayInfo.dayName}</Text>
              <MaterialCommunityIcons name="chevron-right" size={12} color={Colors.secondary} />
            </View>
          </TouchableOpacity>

          {/* Segmented Control */}
          <View style={styles.segmentedBox}>
            {['kemarin', 'hari-ini', 'besok'].map((t) => (
              <TouchableOpacity
                key={t}
                style={[styles.segBtn, dayTab === t && styles.segBtnActive]}
                onPress={() => setDayTab(t)}
                activeOpacity={0.8}
              >
                <Text style={[styles.segBtnText, dayTab === t && styles.segBtnTextActive]}>
                  {t === 'hari-ini' ? 'Hari Ini' : t === 'kemarin' ? 'Kemarin' : 'Besok'}
                </Text>
              </TouchableOpacity>
            ))}
          </View>
        </View>

        {/* Source & Timezone Badge */}
        <View style={styles.sourceBadgeRow}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 4 }}>
            <MaterialCommunityIcons name="shield-check" size={14} color={Colors.secondary} />
            <Text style={styles.sourceText}>{daySource}</Text>
          </View>
          <Text style={styles.tzText}>
            {(currentCity?.timezone === 9 ? 'WIT' : currentCity?.timezone === 8 ? 'WITA' : 'WIB')} (UTC+{currentCity?.timezone || 7})
          </Text>
        </View>

        {/* Prayer Rows */}
        <View style={styles.prayerList}>
          {prayerRows.map((p) => (
            <View
              key={p.key}
              style={[
                styles.prayerCardRow,
                p.highlight && styles.prayerCardHighlight,
              ]}
            >
              <View style={[styles.pIconBox, p.highlight && styles.pIconBoxHighlight]}>
                <MaterialCommunityIcons
                  name={p.icon}
                  size={20}
                  color={p.highlight ? '#ffffff' : Colors.primary}
                />
              </View>
              <View style={{ flex: 1 }}>
                <Text style={[styles.pName, p.highlight && styles.pNameHighlight]}>{p.name}</Text>
                <Text style={styles.pSub}>{p.sub}</Text>
              </View>
              <Text style={[styles.pTime, p.highlight && styles.pTimeHighlight]}>{p.time}</Text>
            </View>
          ))}
        </View>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: 'transparent',
  },
  content: {
    paddingBottom: 120,
    paddingHorizontal: 16,
    paddingTop: 12,
  },
  locationCard: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(255, 255, 255, 0.76)',
    borderRadius: 22,
    padding: 14,
    borderWidth: 1,
    borderColor: 'rgba(255, 255, 255, 0.92)',
    gap: 12,
    marginBottom: 12,
  },
  locIcon: {
    width: 38,
    height: 38,
    borderRadius: 12,
    backgroundColor: '#00272112',
    alignItems: 'center',
    justifyContent: 'center',
  },
  locCity: {
    fontSize: 15,
    fontWeight: 'bold',
    color: '#002721',
  },
  provinceBadge: {
    backgroundColor: '#fe932c20',
    paddingHorizontal: 8,
    paddingVertical: 1,
    borderRadius: 8,
  },
  provinceText: {
    fontSize: 10,
    color: '#c27803',
    fontWeight: '700',
  },
  locCoords: {
    fontSize: 11,
    color: '#6f7975',
    marginTop: 2,
  },
  changeCityBtn: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 12,
    backgroundColor: '#f1f5f3',
  },
  changeCityText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#002721',
  },
  compassCard: {
    backgroundColor: 'rgba(255, 255, 255, 0.78)',
    borderRadius: 28,
    padding: 18,
    alignItems: 'center',
    borderWidth: 1,
    borderColor: 'rgba(255, 255, 255, 0.94)',
    marginBottom: 16,
  },
  compassOuter: {
    width: 250,
    height: 250,
    alignItems: 'center',
    justifyContent: 'center',
  },
  compassDial: {
    width: 240,
    height: 240,
    borderRadius: 120,
    borderWidth: 2,
    borderColor: '#f1f5f3',
    position: 'absolute',
    alignItems: 'center',
    justifyContent: 'center',
  },
  cardinalN: { position: 'absolute', top: 6, fontSize: 13, fontWeight: 'bold', color: '#ba1a1a' },
  cardinalE: { position: 'absolute', right: 10, fontSize: 13, fontWeight: 'bold', color: '#6f7975' },
  cardinalS: { position: 'absolute', bottom: 6, fontSize: 13, fontWeight: 'bold', color: '#6f7975' },
  cardinalB: { position: 'absolute', left: 10, fontSize: 13, fontWeight: 'bold', color: '#6f7975' },
  needleLine: {
    position: 'absolute',
    width: 2,
    height: 210,
    backgroundColor: 'transparent',
    alignItems: 'center',
    justifyContent: 'flex-start',
  },
  kabahNeedleBadge: {
    width: 32,
    height: 32,
    borderRadius: 16,
    backgroundColor: '#fe932c',
    alignItems: 'center',
    justifyContent: 'center',
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.2,
    shadowRadius: 4,
    elevation: 3,
  },
  centerHub: {
    width: 130,
    height: 130,
    borderRadius: 65,
    backgroundColor: '#ffffff',
    alignItems: 'center',
    justifyContent: 'center',
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.08,
    shadowRadius: 6,
    elevation: 4,
    borderWidth: 1,
    borderColor: '#e2e8e5',
  },
  bearingText: {
    fontSize: 20,
    fontWeight: 'bold',
    color: '#002721',
  },
  bearingSub: {
    fontSize: 11,
    fontWeight: '700',
    color: '#fe932c',
  },
  distanceText: {
    fontSize: 9,
    color: '#6f7975',
    marginTop: 2,
  },
  actionBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#002721',
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderRadius: 20,
    marginTop: 14,
  },
  actionBannerAligned: {
    backgroundColor: '#006c4c',
  },
  actionBannerText: {
    color: '#ffffff',
    fontSize: 12,
    fontWeight: '700',
  },
  kemenagNote: {
    fontSize: 10,
    color: '#6f7975',
    marginTop: 8,
  },
  timetableSection: {
    gap: 10,
  },
  dayControlRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  timetableTitle: {
    fontSize: 16,
    fontWeight: 'bold',
    color: '#002721',
    fontFamily: 'serif',
  },
  timetableHijri: {
    fontSize: 11,
    color: '#6f7975',
    marginTop: 2,
  },
  segmentedBox: {
    flexDirection: 'row',
    backgroundColor: '#e2e8e5',
    padding: 3,
    borderRadius: 20,
  },
  segBtn: {
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: 16,
  },
  segBtnActive: {
    backgroundColor: '#ffffff',
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.1,
    shadowRadius: 2,
    elevation: 2,
  },
  segBtnText: {
    fontSize: 11,
    fontWeight: '600',
    color: '#6f7975',
  },
  segBtnTextActive: {
    color: '#002721',
    fontWeight: 'bold',
  },
  sourceBadgeRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    backgroundColor: '#f1f5f3',
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 12,
  },
  sourceText: {
    fontSize: 11,
    fontWeight: '600',
    color: '#002721',
  },
  tzText: {
    fontSize: 10,
    fontWeight: '700',
    color: '#fe932c',
  },
  prayerList: {
    gap: 8,
  },
  prayerCardRow: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#ffffff',
    borderRadius: 16,
    padding: 12,
    borderWidth: 1,
    borderColor: '#e2e8e5',
    gap: 12,
  },
  prayerCardHighlight: {
    backgroundColor: '#002721',
    borderColor: '#002721',
  },
  pIconBox: {
    width: 36,
    height: 36,
    borderRadius: 10,
    backgroundColor: '#00272110',
    alignItems: 'center',
    justifyContent: 'center',
  },
  pIconBoxHighlight: {
    backgroundColor: '#fe932c',
  },
  pName: {
    fontSize: 14,
    fontWeight: 'bold',
    color: '#002721',
  },
  pNameHighlight: {
    color: '#ffffff',
  },
  pSub: {
    fontSize: 10,
    color: '#6f7975',
    marginTop: 1,
  },
  pTime: {
    fontSize: 16,
    fontWeight: 'bold',
    color: '#002721',
    fontFamily: 'serif',
  },
  pTimeHighlight: {
    color: '#fe932c',
  },
  compassTopMeta: {
    width: '100%',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 8,
  },
  sensorStatusPill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#f1f5f3',
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: 999,
  },
  sensorDot: {
    width: 7,
    height: 7,
    borderRadius: 4,
  },
  sensorStatusText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#002721',
  },
  calibrateBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    backgroundColor: '#00272112',
    paddingHorizontal: 10,
    paddingVertical: 5,
    borderRadius: 999,
  },
  calibrateBtnText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#002721',
  },
  topPhoneMarker: {
    width: 0,
    height: 0,
    borderLeftWidth: 7,
    borderRightWidth: 7,
    borderBottomWidth: 10,
    borderLeftColor: 'transparent',
    borderRightColor: 'transparent',
    borderBottomColor: '#fe932c',
    marginBottom: 4,
  },
  compassDialAligned: {
    borderColor: '#059669',
    borderWidth: 2.5,
  },
  lowAccuracyWarning: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: '#fef3c7',
    paddingHorizontal: 12,
    paddingVertical: 7,
    borderRadius: 12,
    marginTop: 10,
  },
  lowAccuracyText: {
    fontSize: 11,
    fontWeight: '600',
    color: '#92400e',
  },
  calibBackdrop: {
    flex: 1,
    backgroundColor: 'rgba(0, 0, 0, 0.55)',
    alignItems: 'center',
    justifyContent: 'center',
    padding: 24,
  },
  calibCard: {
    width: '100%',
    backgroundColor: '#ffffff',
    borderRadius: 24,
    padding: 22,
    alignItems: 'center',
  },
  calibIconWrap: {
    width: 68,
    height: 68,
    borderRadius: 34,
    backgroundColor: '#ecfdf5',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 12,
  },
  calibTitle: {
    fontSize: 16,
    fontWeight: 'bold',
    color: '#002721',
    textAlign: 'center',
    marginBottom: 8,
  },
  calibDesc: {
    fontSize: 12.5,
    color: '#475569',
    textAlign: 'center',
    lineHeight: 19,
    marginBottom: 14,
  },
  calibTipsBox: {
    width: '100%',
    backgroundColor: '#f8faf9',
    borderRadius: 14,
    padding: 12,
    gap: 6,
    marginBottom: 16,
  },
  calibTipItem: {
    fontSize: 12,
    color: '#002721',
    fontWeight: '600',
  },
  calibCloseBtn: {
    width: '100%',
    backgroundColor: Colors.primary,
    borderRadius: 14,
    paddingVertical: 12,
    alignItems: 'center',
  },
  calibCloseBtnText: {
    color: '#ffffff',
    fontSize: 13,
    fontWeight: 'bold',
  },
});

