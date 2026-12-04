import fs from 'node:fs';

// Patch for Node.js on Windows where fs.realpathSync.native fails with EPERM in sandboxed environments
if (fs.realpathSync && fs.realpathSync.native) {
  fs.realpathSync.native = fs.realpathSync;
}

import '@testing-library/jest-dom';
