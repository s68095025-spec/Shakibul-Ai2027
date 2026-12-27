// Vercel serverless entry for every /api/* route.
const { handle } = require('../lib/core');
module.exports = (req, res) => handle(req, res);
