import Fastify, { FastifyInstance, FastifyRequest, FastifyReply } from 'fastify';
import { z } from 'zod';

export function buildServer(): FastifyInstance {
  const fastify = Fastify({
    logger: false
  });

  // Health check
  fastify.get('/health', async () => {
    return { status: 'ok', timestamp: new Date().toISOString() };
  });

  // Schema validation using Zod
  const TransactionSyncSchema = z.object({
    id: z.string().uuid(),
    amount: z.number().positive(),
    currency: z.string().default('INR'),
    type: z.enum(['DEBIT', 'CREDIT']),
    category: z.string(),
    merchant: z.string().nullable().optional(),
    accountIdentifier: z.string().nullable().optional(),
    referenceId: z.string().nullable().optional(),
    transactionDate: z.number(),
    status: z.enum(['SUCCESS', 'PENDING', 'FAILED', 'REVERSED']),
    reviewStatus: z.enum(['CONFIRMED', 'REVIEW_REQUIRED', 'REJECTED'])
  });

  // In-memory mock store for cloud sync demo
  const mockTransactions = new Map<string, any>();

  // Synchronize transaction endpoint (Idempotent)
  fastify.post('/api/v1/transactions', async (request: FastifyRequest, reply: FastifyReply) => {
    const parseResult = TransactionSyncSchema.safeParse(request.body);
    if (!parseResult.success) {
      return reply.status(400).send({
        error: 'Validation failed',
        details: parseResult.error.issues
      });
    }

    const txn = parseResult.data;
    mockTransactions.set(txn.id, txn);
    return reply.status(201).send({
      message: 'Transaction synced successfully',
      data: txn
    });
  });

  // List transactions
  fastify.get('/api/v1/transactions', async () => {
    return {
      data: Array.from(mockTransactions.values())
    };
  });

  // Monthly summary
  fastify.get('/api/v1/dashboard/summary', async () => {
    const txns = Array.from(mockTransactions.values());
    let totalExpense = 0;
    let totalIncome = 0;
    for (const t of txns) {
      if (t.reviewStatus === 'CONFIRMED') {
        if (t.type === 'DEBIT') totalExpense += t.amount;
        if (t.type === 'CREDIT') totalIncome += t.amount;
      }
    }
    return {
      totalExpense,
      totalIncome,
      netBalance: totalIncome - totalExpense,
      totalCount: txns.length
    };
  });

  return fastify;
}

if (process.env.NODE_ENV !== 'test' && require.main === module) {
  const server = buildServer();
  const PORT = process.env.PORT ? parseInt(process.env.PORT) : 3000;
  server.listen({ port: PORT, host: '0.0.0.0' }, (err, address) => {
    if (err) {
      console.error(err);
      process.exit(1);
    }
    console.log(`Fastify sync backend listening on ${address}`);
  });
}
