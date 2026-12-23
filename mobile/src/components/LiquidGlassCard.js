import React from 'react';
import { View, StyleSheet, Platform } from 'react-native';
import { BlurView } from 'expo-blur';
import { LinearGradient } from 'expo-linear-gradient';
import { getThemeColors } from '../theme/colors';

/**
 * LiquidGlassCard — Komponen kartu kaca ala iOS 26/27
 * Menggabungkan native BlurView (dimezisBlurView di Android & UIBlurEffect di iOS)
 * dengan specular highlight gradient rim agar terasa seperti kaca cair.
 */
export default function LiquidGlassCard({
  children,
  style,
  contentStyle,
  isDarkMode = false,
  intensity = 34,
  radius = 24,
  variant = 'default', // 'default' | 'strong' | 'gold' | 'emerald'
}) {
  const theme = getThemeColors(isDarkMode);

  const bgOverlay =
    variant === 'gold'
      ? isDarkMode
        ? 'rgba(180, 83, 9, 0.22)'
        : 'rgba(255, 251, 235, 0.78)'
      : variant === 'emerald'
        ? isDarkMode
          ? 'rgba(6, 78, 59, 0.45)'
          : 'rgba(236, 253, 245, 0.78)'
        : variant === 'strong'
          ? theme.glassBgStrong
          : theme.glassBg;

  const borderColor =
    variant === 'gold'
      ? isDarkMode
        ? 'rgba(251, 191, 36, 0.35)'
        : 'rgba(245, 158, 11, 0.38)'
      : variant === 'emerald'
        ? isDarkMode
          ? 'rgba(52, 211, 153, 0.35)'
          : 'rgba(5, 150, 105, 0.25)'
        : theme.glassBorder;

  return (
    <View
      style={[
        styles.wrapper,
        {
          borderRadius: radius,
          borderColor,
          shadowColor: isDarkMode ? '#000000' : '#002721',
        },
        style,
      ]}
    >
      <BlurView
        intensity={intensity}
        tint={isDarkMode ? 'dark' : 'light'}
        experimentalBlurMethod={Platform.OS === 'android' ? 'dimezisBlurView' : undefined}
        style={[StyleSheet.absoluteFill, { borderRadius: radius }]}
      />
      <LinearGradient
        colors={theme.glassSpecular}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
        style={[StyleSheet.absoluteFill, { borderRadius: radius, opacity: 0.45 }]}
        pointerEvents="none"
      />
      <View
        style={[
          styles.inner,
          { backgroundColor: bgOverlay, borderRadius: radius },
          contentStyle,
        ]}
      >
        {children}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrapper: {
    overflow: 'hidden',
    borderWidth: 1,
    shadowOffset: { width: 0, height: 8 },
    shadowOpacity: 0.1,
    shadowRadius: 18,
    elevation: 4,
  },
  inner: {
    width: '100%',
  },
});
