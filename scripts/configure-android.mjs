import fs from 'fs';
import path from 'path';

const androidDir = path.resolve('android');
if (!fs.existsSync(androidDir)) {
  console.error('Error: android/ directory not found. Run "npx cap add android" first.');
  process.exit(1);
}

// 1. Apply universal variables.gradle (minSdkVersion 21, compileSdkVersion 34, targetSdkVersion 34)
const templateVarsPath = path.resolve('android-config/variables.gradle');
const targetVarsPath = path.join(androidDir, 'variables.gradle');
fs.copyFileSync(templateVarsPath, targetVarsPath);
console.log('Applied universal SDK settings to android/variables.gradle (minSdk=21, compileSdk=34, targetSdk=34).');

// 2. Patch android/app/src/main/AndroidManifest.xml
const manifestPath = path.join(androidDir, 'app/src/main/AndroidManifest.xml');
let manifest = fs.readFileSync(manifestPath, 'utf8');

if (!manifest.includes('xmlns:tools=')) {
  manifest = manifest.replace(
    '<manifest xmlns:android="http://schemas.android.com/apk/res/android"',
    '<manifest xmlns:android="http://schemas.android.com/apk/res/android"\n    xmlns:tools="http://schemas.android.com/tools"'
  );
}

if (!manifest.includes('tools:overrideLibrary')) {
  manifest = manifest.replace(
    /<application\b/,
    '    <uses-sdk tools:overrideLibrary="com.getcapacitor.android,com.capacitorjs.plugins.filesystem,com.capacitorjs.plugins.share" />\n\n    <application'
  );
}

// Clean up any plain READ/WRITE_EXTERNAL_STORAGE lines without maxSdkVersion so we don't duplicate
manifest = manifest.replace(/<uses-permission android:name="android\.permission\.(READ|WRITE)_EXTERNAL_STORAGE"[^>]*\/>\s*/g, '');

const requiredPermissions = [
  '<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />',
  '<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="32" />',
  '<uses-permission android:name="android.permission.INTERNET" />'
];

const missingPerms = requiredPermissions.filter((perm) => {
  const nameMatch = perm.match(/android:name="([^"]+)"/);
  return nameMatch && !manifest.includes(nameMatch[1]);
});

if (missingPerms.length > 0) {
  manifest = manifest.replace(
    /<application\b/,
    `${missingPerms.map((p) => `    ${p}`).join('\n')}\n\n    <application`
  );
}

if (!manifest.includes('<queries>')) {
  const queriesBlock = `    <queries>
        <package android:name="com.whatsapp" />
        <package android:name="com.whatsapp.w4b" />
        <intent>
            <action android:name="android.intent.action.VIEW" />
            <data android:scheme="https" />
        </intent>
    </queries>\n\n`;
  manifest = manifest.replace(/<application\b/, `${queriesBlock}    <application`);
}

if (!manifest.includes('android:usesCleartextTraffic')) {
  manifest = manifest.replace(/<application\b/, '<application\n        android:usesCleartextTraffic="true"');
}

fs.writeFileSync(manifestPath, manifest, 'utf8');
console.log('Patched android/app/src/main/AndroidManifest.xml for API 21-34 compatibility.');
