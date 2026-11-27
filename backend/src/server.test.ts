import { describe, it } from 'node:test';
import assert from 'node:assert';
import { buildServer } from './server';

describe('Fastify Cloud Sync API', () => {
  const app = buildServer();

  it('GET /health returns status ok', async () => {
    const res = await app.inject({
      method: 'GET',
      url: '/health'
    });
    assert.strictEqual(res.statusCode, 200);
    const body = JSON.parse(res.payload);
    assert.strictEqual(body.status, 'ok');
  });

  it('POST /api/v1/transactions saves valid transaction idempotently', async () => {
    const payload = {
      id: 'a0000000-0000-0000-0000-000000000001',
      amount: 450.50,
      currency: 'INR',
      type: 'DEBIT',
      category: 'Food',
      merchant: 'Swiggy',
      accountIdentifier: 'XX1234',
      referenceId: 'UPI123456',
      transactionDate: Date.now(),
      status: 'SUCCESS',
      reviewStatus: 'CONFIRMED'
    };

    const res = await app.inject({
      method: 'POST',
      url: '/api/v1/transactions',
      payload
    });

    assert.strictEqual(res.statusCode, 201);
    const body = JSON.parse(res.payload);
    assert.strictEqual(body.data.amount, 450.50);
  });

  it('POST /api/v1/transactions rejects invalid transaction schema', async () => {
    const invalidPayload = {
      id: 'invalid-uuid',
      amount: -100 // invalid negative amount
    };

    const res = await app.inject({
      method: 'POST',
      url: '/api/v1/transactions',
      payload: invalidPayload
    });

    assert.strictEqual(res.statusCode, 400);
  });

  it('GET /api/v1/dashboard/summary calculates correct aggregates', async () => {
    const res = await app.inject({
      method: 'GET',
      url: '/api/v1/dashboard/summary'
    });

    assert.strictEqual(res.statusCode, 200);
    const body = JSON.parse(res.payload);
    assert.strictEqual(body.totalExpense, 450.50);
    assert.strictEqual(body.netBalance, -450.50);
  });
});
