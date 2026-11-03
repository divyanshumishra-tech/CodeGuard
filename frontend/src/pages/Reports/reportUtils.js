
export async function fetchAllAnalyses(api, pageSize = 100) {
  const firstResponse = await api.get("/analyses", {
    params: { page: 0, size: pageSize },
  });

  const firstPage = firstResponse.data;
  const allAnalyses = [...(firstPage.content ?? [])];
  const totalPages = firstPage.totalPages ?? 0;

  for (let page = 1; page < totalPages; page += 1) {
    const response = await api.get("/analyses", {
      params: { page, size: pageSize },
    });

    allAnalyses.push(...(response.data.content ?? []));
  }

  return allAnalyses;
}
