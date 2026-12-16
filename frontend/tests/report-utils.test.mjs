import test from 'node:test';
import assert from 'node:assert/strict';
import {csvCell,reportCsv,matchRows,reportPath} from '../src/reportUtils.js';
test('CSV quotes commas, quotes and newlines',()=>assert.equal(reportCsv(['Name','Amount'],[['A,"B"\nC',120.5]]),'"Name","Amount"\r\n"A,""B""\nC","120.5"'));
test('CSV neutralizes formula-like text but keeps real numeric negatives',()=>{assert.equal(csvCell('=HYPERLINK("test")'),'"\'=HYPERLINK(""test"")"');assert.equal(csvCell('  +123'),'"\'  +123"');assert.equal(csvCell('@SUM(1)'),'"\'@SUM(1)"');assert.equal(csvCell(-10),'"-10"');});
test('case insensitive detail search and empty search',()=>{const rows=[['SO-0009','Completed',157000],['SO-0011','Pending',5700]];assert.deepEqual(matchRows(rows,'completed'),[rows[0]]);assert.deepEqual(matchRows(rows,' 5700 '),rows);assert.equal(matchRows(rows,' '),rows);assert.deepEqual(matchRows(rows,'missing'),[]);});
test('report date filters encoded and inventory ignores dates',()=>{assert.equal(reportPath('sales','2026-12-01','2026-12-13'),'/reports/sales?from=2026-12-01&to=2026-12-13');assert.equal(reportPath('finance','','2026-12-13'),'/reports/finance?to=2026-12-13');assert.equal(reportPath('inventory','2026-12-01','2026-12-13'),'/reports/inventory');assert.equal(reportPath('delivery','',''),'/reports/delivery');});
