const fs = require('node:fs');
const path = require('node:path');
const { spawnSync } = require('node:child_process');

const projectRoot = path.resolve(__dirname, '..');
const androidDirectory = path.join(projectRoot, 'android');
const gradleCommand = process.platform === 'win32' ? 'gradlew.bat' : './gradlew';
const gradleArgs = process.argv.slice(2);
const result = spawnSync(gradleCommand, gradleArgs.length ? gradleArgs : ['assembleDebug'], {
  cwd: androidDirectory,
  stdio: 'inherit',
  shell: process.platform === 'win32'
});

if (result.error) {
  throw result.error;
}

if (result.status !== 0) {
  process.exit(result.status || 1);
}

const apkPath = path.join(androidDirectory, 'app', 'build', 'outputs', 'apk', 'debug', 'app-debug.apk');
if (!fs.existsSync(apkPath)) {
  throw new Error(`Gradle completed without generating the expected APK: ${apkPath}`);
}

console.log(`Debug APK generated: ${apkPath}`);
