import React, { useEffect, useRef, useState } from 'react';
import {
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  Animated,
  Platform,
} from 'react-native';
import { BlurView } from 'expo-blur';
import { LinearGradient } from 'expo-linear-gradient';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import * as Haptics from 'expo-haptics';
import { Colors, getThemeColors } from '../theme/colors';

/**
 * LiquidGlassTabBar — iOS 26/27 Floating Liquid Glass Capsule Dock
 * Fitur:
 * - Kapsul melayang dengan frosted glass blur + kilau specular border atas/bawah
 * - Sliding Liquid Glass Lens yang meluncur halus dengan Animated.spring saat berpindah tab
 * - Haptic feedback ringan saat berpindah tab
 */
export default function LiquidGlassTabBar({
  items = [],
  activeKey,
  onSelect,
  isDarkMode = false,
}) {
  const theme = getThemeColors(isDarkMode);
  const [barWidth, setBarWidth] = useState(0);
  const activeIndex = Math.max(
    0,
    items.findIndex((i) => i.key === activeKey)
  );

  const slideAnim = useRef(new Animated.Value(activeIndex)).current;

  useEffect(() => {
    Animated.spring(slideAnim, {
      toValue: activeIndex,
      tension: 85,
      friction: 11,
      useNativeDriver: true,
    }).start();
  }, [activeIndex]);

  const innerPadding = 6;
  const itemWidth =
    barWidth > innerPadding * 2 && items.length > 0
      ? (barWidth - innerPadding * 2) / items.length
      : 0;

  const translateX = slideAnim.interpolate({
    inputRange: items.map((_, idx) => idx),
    outputRange: items.map((_, idx) => idx * itemWidth),
  });

  const handlePress = (key) => {
    if (key !== activeKey) {
      try {
        Haptics.selectionAsync();
      } catch (e) {}
      onSelect && onSelect(key);
    }
  };

  return (
    <View style={styles.dockOuter} pointerEvents="box-none">
      <View
        onLayout={(e) => setBarWidth(e.nativeEvent.layout.width)}
        style={[
          styles.dockShell,
          {
            borderColor: theme.dockLensBorder,
            shadowColor: isDarkMode ? '#000000' : '#002721',
          },
        ]}
      >
        {/* Frosted Glass Blur Layer */}
        <BlurView
          intensity={Platform.OS === 'ios' ? 65 : 50}
          tint={isDarkMode ? 'dark' : 'light'}
          experimentalBlurMethod={Platform.OS === 'android' ? 'dimezisBlurView' : undefined}
          style={StyleSheet.absoluteFill}
        />

        {/* Translucent Tint Layer */}
        <View
          style={[
            StyleSheet.absoluteFill,
            { backgroundColor: theme.dockBg },
          ]}
          pointerEvents="none"
        />

        {/* Specular Top-Down Glass Highlight */}
        <LinearGradient
          colors={
            isDarkMode
              ? ['rgba(255,255,255,0.16)', 'rgba(255,255,255,0.02)', 'rgba(52,211,153,0.08)']
              : ['rgba(255,255,255,0.90)', 'rgba(255,255,255,0.18)', 'rgba(255,255,255,0.45)']
          }
          start={{ x: 0, y: 0 }}
          end={{ x: 0, y: 1 }}
          style={StyleSheet.absoluteFill}
          pointerEvents="none"
        />

        {/* Sliding Liquid Glass Active Lens */}
        {itemWidth > 0 && (
          <Animated.View
            pointerEvents="none"
            style={[
              styles.slidingLens,
              {
                width: itemWidth,
                backgroundColor: theme.dockLens,
                borderColor: theme.dockLensBorder,
                transform: [{ translateX }],
              },
            ]}
          />
        )}

        {/* Nav Buttons */}
        <View style={styles.itemsRow}>
          {items.map((item) => {
            const isActive = item.key === activeKey;
            const activeColor = isDarkMode ? '#34d399' : Colors.primary;
            const inactiveColor = isDarkMode ? '#8fa9a2' : '#5b706a';

            return (
              <TouchableOpacity
                key={item.key}
                style={styles.navItem}
                onPress={() => handlePress(item.key)}
                activeOpacity={0.8}
              >
                <MaterialCommunityIcons
                  name={isActive ? item.activeIcon : item.icon}
                  size={isActive ? 23 : 21}
                  color={isActive ? activeColor : inactiveColor}
                />
                <Text
                  numberOfLines={1}
                  style={[
                    styles.navLabel,
                    { color: isActive ? activeColor : inactiveColor },
                    isActive && styles.navLabelActive,
                  ]}
                >
                  {item.label}
                </Text>
              </TouchableOpacity>
            );
          })}
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  dockOuter: {
    position: 'absolute',
    left: 14,
    right: 14,
    bottom: Platform.OS === 'android' ? 18 : 22,
    zIndex: 40,
  },
  dockShell: {
    height: 68,
    borderRadius: 34,
    overflow: 'hidden',
    borderWidth: 1.2,
    paddingHorizontal: 6,
    justifyContent: 'center',
    shadowOffset: { width: 0, height: 12 },
    shadowOpacity: 0.22,
    shadowRadius: 24,
    elevation: 14,
  },
  slidingLens: {
    position: 'absolute',
    left: 6,
    top: 6,
    bottom: 6,
    borderRadius: 28,
    borderWidth: 1,
  },
  itemsRow: {
    flexDirection: 'row',
    alignItems: 'center',
    height: '100%',
  },
  navItem: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    height: '100%',
    gap: 2,
  },
  navLabel: {
    fontSize: 10,
    fontWeight: '600',
    letterSpacing: 0.1,
  },
  navLabelActive: {
    fontWeight: '800',
  },
});
