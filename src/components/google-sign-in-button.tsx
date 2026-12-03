import * as AuthSession from 'expo-auth-session'
import {
  GoogleSignin,
} from '@react-native-google-signin/google-signin'
import { useEffect, useState } from 'react'
import {
  Platform,
  Pressable,
  StyleSheet,
  Text,
  View,
} from 'react-native'

// Information the parent screen sends to the API
export type GoogleAuthorization = {
  code?: string
  codeVerifier?: string
  redirectUri?: string
  clientId: string
  serverAuthCode?: string
}

type GoogleSignInButtonProps = {
  // Sends the Google authorization details to the parent screen
  onAuthorization: (authorization: GoogleAuthorization) => void
}

// The web client is used by the server to exchange the native code
const webClientId = process.env.EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID

// Creates the callback URL used by the browser flow
const redirectUri = AuthSession.makeRedirectUri({
  scheme: 'project3',
  path: 'auth/callback',
})

// Google endpoint used by the browser flow
const discovery = {
  authorizationEndpoint: 'https://accounts.google.com/o/oauth2/v2/auth',
}

export function GoogleSignInButton({
  onAuthorization,
}: GoogleSignInButtonProps) {
  const [message, setMessage] = useState('')

  // Configures the native Google library on Android
  useEffect(() => {
    if (Platform.OS !== 'web') {
      GoogleSignin.configure({
        webClientId: webClientId ?? '',
        offlineAccess: true,
      })
    }
  }, [])

  // Prepares the browser request used on web
  const [request, , promptAsync] = AuthSession.useAuthRequest(
    {
      clientId: webClientId ?? '',
      redirectUri,
      responseType: AuthSession.ResponseType.Code,
      scopes: ['openid', 'profile', 'email'],
      usePKCE: true,
    },
    discovery
  )

  // Starts the correct Google sign in flow for the platform
  async function startSignIn() {
    setMessage('')

    try {
      // Uses the native Google library on Android
      if (Platform.OS !== 'web') {
        const result = await GoogleSignin.signIn()

        // Stops when the user closes or cancels the sign in page
        if (result.type !== 'success') {
          return
        }

        // Reads the server code returned by native Google sign in
        const serverAuthCode = result.data.serverAuthCode

        // The server code is required by the API
        if (!serverAuthCode || !webClientId) {
          setMessage(
            'Google did not return the information needed to sign in.'
          )
          return
        }

        // Sends the native code to the parent screen
        onAuthorization({
          clientId: webClientId,
          serverAuthCode,
        })
        return
      }

      // Uses the browser flow on web
      const result = await promptAsync()

      // Stops when the user closes or cancels the sign in page
      if (result.type !== 'success') {
        return
      }

      // Reads the authorization code returned by Google
      const code = result.params.code

      // Gets the verifier created for this request
      const codeVerifier = request?.codeVerifier

      // Both values are required by the API
      if (!code || !codeVerifier || !webClientId) {
        setMessage(
          'Google did not return the information needed to sign in.'
        )
        return
      }

      // Sends the browser authorization details to the parent screen
      onAuthorization({
        code,
        codeVerifier,
        redirectUri,
        clientId: webClientId,
      })
    } catch (error) {
            // Reads the native Google error details
            const googleError = error as {
              code?: string
              message?: string
            }

            // Prints the complete error in the development terminal
            console.error('Google sign in error', error)

            // Shows the useful error code on the device
            setMessage(
              `Google sign in failed: ${googleError.code ?? 'unknown'}`
            )
          }
  }

  return (
    <View>
      <Pressable
        accessibilityRole="button"
        disabled={!webClientId || (Platform.OS === 'web' && !request)}
        onPress={startSignIn}
        style={({ pressed }) => [
          styles.button,
          (!webClientId || (Platform.OS === 'web' && !request)) &&
            styles.disabledButton,
          pressed && styles.pressedButton,
        ]}
      >
        <Text style={styles.buttonText}>Continue with Google</Text>
      </Pressable>

      {message ? <Text style={styles.message}>{message}</Text> : null}
    </View>
  )
}

const styles = StyleSheet.create({
  button: {
    alignItems: 'center',
    backgroundColor: '#ffffff',
    borderColor: '#cbd5e1',
    borderRadius: 10,
    borderWidth: 1,
    paddingHorizontal: 18,
    paddingVertical: 14,
  },
  buttonText: {
    color: '#334155',
    fontSize: 16,
    fontWeight: '600',
  },
  disabledButton: {
    opacity: 0.5,
  },
  pressedButton: {
    opacity: 0.8,
  },
  message: {
    color: '#b91c1c',
    fontSize: 14,
    marginTop: 10,
  },
})