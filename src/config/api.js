import { Platform } from 'react-native';

//Use as base URL so the URLs work regardless of platform
export const API_BASE_URL = Platform.OS === 'web'
  ? process.env.EXPO_PUBLIC_WEB_API_URL
  : process.env.EXPO_PUBLIC_NATIVE_API_URL;