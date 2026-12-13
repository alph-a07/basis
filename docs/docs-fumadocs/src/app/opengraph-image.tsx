import { ImageResponse } from 'next/og';

export const dynamic = 'force-static';
export const alt = 'Basis — Android-first Compose design system';
export const size = { width: 1200, height: 630 };
export const contentType = 'image/png';

export default function OpenGraphImage() {
  return new ImageResponse(
    (
      <div
        style={{
          width: '100%',
          height: '100%',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'center',
          padding: '80px',
          backgroundColor: '#0b0f14',
          color: '#e8edf2',
          fontFamily: 'sans-serif',
        }}
      >
        <div style={{ fontSize: 96, fontWeight: 700, letterSpacing: '-2px' }}>Basis</div>
        <div style={{ marginTop: 24, fontSize: 36, color: '#9db0c3', maxWidth: 880 }}>
          An Android-first Jetpack Compose design system. A brand color in, a resolved, accessible
          theme out.
        </div>
      </div>
    ),
    size,
  );
}
