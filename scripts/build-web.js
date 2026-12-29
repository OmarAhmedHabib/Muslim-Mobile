const fs = require('node:fs');
const path = require('node:path');

const projectRoot = path.resolve(__dirname, '..');
const webDirectory = path.join(projectRoot, 'www');
const webAssets = ['index.html', 'CSS', 'JS'];

for (const asset of webAssets) {
  const source = path.join(projectRoot, asset);
  const destination = path.join(webDirectory, asset);

  if (!fs.existsSync(source)) {
    throw new Error(`Required web asset is missing: ${source}`);
  }

  if (fs.statSync(source).isDirectory()) {
    fs.cpSync(source, destination, { recursive: true });
  } else {
    fs.mkdirSync(path.dirname(destination), { recursive: true });
    fs.copyFileSync(source, destination);
  }
}

console.log(`Web assets prepared in ${webDirectory}`);
