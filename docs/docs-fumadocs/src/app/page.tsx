import Link from 'next/link';

export default function HomePage() {
  return (
    <main className="mx-auto flex min-h-screen w-full max-w-3xl flex-col items-start justify-center gap-6 px-6 py-24">
      <h1 className="text-4xl font-semibold tracking-tight">Basis</h1>
      <p className="text-lg">
        An Android-first Jetpack Compose design system. A brand color in, a resolved, accessible theme out.
      </p>
      <nav className="flex gap-4">
        <Link href="/docs" className="underline underline-offset-4">
          Documentation
        </Link>
        <Link href="/studio" className="underline underline-offset-4">
          Studio
        </Link>
      </nav>
    </main>
  );
}
