import {test} from 'node:test';
import assert from 'node:assert/strict';
import {matchesRecord,newestFirst,pageSlice} from '../src/registerUtils.js';
test('reference and customer search ignore case and whitespace',()=>{assert.equal(matchesRecord(' so-0018 SAHAN ','SO-0018','sahan','Cardiff'),true);assert.equal(matchesRecord('SO-0019','SO-0018','sahan'),false)});
test('sort newest without changing source',()=>{const rows=[{id:1},{id:12},{id:3}];assert.deepEqual(newestFirst(rows,'id').map(r=>r.id),[12,3,1]);assert.equal(rows[0].id,1)});
test('pagination covers each row once',()=>{const rows=Array.from({length:31},(_,i)=>i);assert.deepEqual([...pageSlice(rows,0).items,...pageSlice(rows,1).items,...pageSlice(rows,2).items],rows);assert.equal(pageSlice(rows,2).from,31)});
test('empty and shrinking list clamps page safely',()=>{assert.equal(pageSlice([],9).from,0);assert.equal(pageSlice([],9).index,0);assert.deepEqual(pageSlice([1,2,3],9).items,[1,2,3]);assert.equal(pageSlice([1],-5).index,0)});
