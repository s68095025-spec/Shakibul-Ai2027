'use strict';

// SHAKIBUL AI — Vercel API Entry Point

const core = require('../lib/core');

// Verify that the main API handler exists.
if (!core || typeof core.handle !== 'function') {
  throw new Error(
    'SHAKIBUL AI ERROR: handle() is missing from lib/core.js exports.'
  );
}

// Handle all /api/* requests.
module.exports = async function handler(req, res) {
  try {
    return await core.handle(req, res);
  } catch (error) {
    console.error('SHAKIBUL AI API ERROR:', error);

    if (res.headersSent) {
      return;
    }

    return res.status(500).json({
      success: false,
      error: 'Internal server error',
      message: 'SHAKIBUL AI API could not process this request.'
    });
  }
};
module.exports = {
  handle,
  parseRss,
  safePath,
  isPrivateHost,
  SECRET_RE,
  runTool
};
