/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  poweredByHeader: false,
  serverExternalPackages: ["firebase-admin", "@google-cloud/storage"],
  outputFileTracingIncludes: {
    "/api/android/latest.apk": ["./release/android/latest.json"],
  },
};

export default nextConfig;
