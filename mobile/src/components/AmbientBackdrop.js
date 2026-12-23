import React from 'react';
import { View, StyleSheet } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { getThemeColors } from '../theme/colors';

/**
 * Ambient Mesh Glow Backdrop
 * Memberikan dimensi cahaya lembut emerald & warm gold di balik seluruh komponen Liquid Glass
 * sehingga efek translucent / frosted BlurView terlihat hidup di Light maupun Dark Mode.
 */
export default function AmbientBackdrop({ isDarkMode = false }) {
  const theme = getThemeColors(isDarkMode);

  return (
    <View pointerEvents="none" style={StyleSheet.absoluteFill}>
      <LinearGradient
        colors={
          isDarkMode
            ? ['#040b0e', '#071419', '#050d11']
            : ['#e7f3ee', '#f3f8f6', '#eef3f1']
        }
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
        style={StyleSheet.absoluteFill}
      />

      {/* Top-Left Soft Emerald Orb */}
      <View
        style={[
          styles.orbTopLeft,
          { backgroundColor: theme.orbPrimary },
        ]}
      />

      {/* Mid-Right Warm Gold Orb */}
      <View
        style={[
          styles.orbMidRight,
          { backgroundColor: theme.orbAccent },
        ]}
      />

      {/* Bottom-Left Deep Teal Orb */}
      <View
        style={[
          styles.orbBottomLeft,
          { backgroundColor: theme.orbTeal },
        ]}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  orbTopLeft: {
    position: 'absolute',
    top: -80,
    left: -70,
    width: 280,
    height: 280,
    borderRadius: 140,
  },
  orbMidRight: {
    position: 'absolute',
    top: 190,
    right: -90,
    width: 260,
    height: 260,
    borderRadius: 130,
  },
  orbBottomLeft: {
    position: 'absolute',
    bottom: 60,
    left: -60,
    width: 240,
    height: 240,
    borderRadius: 120,
  },
});
