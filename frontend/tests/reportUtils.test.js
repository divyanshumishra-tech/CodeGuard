
import test from "node:test";
import assert from "node:assert/strict";
import { fetchAllAnalyses } from "../src/pages/Reports/reportUtils.js";

function createMockApi(totalRecords) {
  const calls = [];

  return {
    calls,
    api: {
      async get(path, { params }) {
        calls.push({ path, ...params });

        const start = params.page * params.size;
        const end = Math.min(start + params.size, totalRecords);

        return {
          data: {
            content: Array.from(
              { length: Math.max(0, end - start) },
              (_, index) => ({ id: start + index + 1 })
            ),
            totalPages: Math.ceil(totalRecords / params.size),
            totalElements: totalRecords,
          },
        };
      },
    },
  };
}

test("fetches all records across multiple pages without duplicates", async () => {
  const { api, calls } = createMockApi(250, 100);

  const records = await fetchAllAnalyses(api, 100);

  assert.equal(records.length, 250);
  assert.deepEqual(
    records.map((record) => record.id),
    Array.from({ length: 250 }, (_, index) => index + 1)
  );
  assert.deepEqual(
    calls.map(({ page }) => page),
    [0, 1, 2]
  );
});

test("handles an empty history", async () => {
  const { api, calls } = createMockApi(0, 100);

  const records = await fetchAllAnalyses(api, 100);

  assert.deepEqual(records, []);
  assert.equal(calls.length, 1);
});

test("handles a dataset smaller than one page", async () => {
  const { api, calls } = createMockApi(17, 100);

  const records = await fetchAllAnalyses(api, 100);

  assert.equal(records.length, 17);
  assert.equal(calls.length, 1);
});

test("propagates API errors", async () => {
  const api = {
    async get() {
      throw new Error("API unavailable");
    },
  };

  await assert.rejects(
    fetchAllAnalyses(api, 100),
    /API unavailable/
  );
});
