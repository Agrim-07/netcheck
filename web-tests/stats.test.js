import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isSteady, meanAbsoluteDifference, median, percent, toMbps } from '../web/js/measure/stats.js';

test('median of odd and even lists', () => {
  assert.equal(median([30, 10, 20]), 20);
  assert.equal(median([40, 10, 20, 30]), 25);
  assert.ok(Number.isNaN(median([])));
});

test('jitter is the average change between samples', () => {
  assert.equal(meanAbsoluteDifference([10, 14, 12, 12]), 2);
  assert.equal(meanAbsoluteDifference([10]), 0);
});

test('bytes over time become megabits per second', () => {
  assert.equal(toMbps(1_250_000, 1000), 10);
  assert.equal(toMbps(100, 0), 0);
});

test('percent handles an empty whole', () => {
  assert.equal(percent(2, 200), 1);
  assert.equal(percent(1, 0), 0);
});

test('a speed is steady when recent samples match the ones before', () => {
  assert.equal(isSteady([100, 101, 99, 100, 100, 101, 100, 99, 102, 100]), true);
  assert.equal(isSteady([40, 50, 60, 70, 80, 90, 95, 100, 105, 110]), false);
  assert.equal(isSteady([100, 100, 100, 100]), false, 'too few samples');
  assert.equal(isSteady(Array(10).fill(0)), false, 'a stalled line is not steady');
});
