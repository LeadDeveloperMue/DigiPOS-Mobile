const fs = require('fs');

const path = '/app/src/main/java/com/digitaltechdynamics/digiposmobile/ui/DigiPosUi.kt';
const content = fs.readFileSync(path, 'utf8');

const anchor = 'fun SettingsPanel(viewModel: DigiPosViewModel) {';
const index = content.indexOf(anchor);

if (index === -1) {
    console.error('Anchor not found');
    process.exit(1);
}

// Keep everything before SettingsPanel
const newContent = content.substring(0, index);

fs.writeFileSync(path, newContent, 'utf8');
console.log('Truncated file before SettingsPanel');
