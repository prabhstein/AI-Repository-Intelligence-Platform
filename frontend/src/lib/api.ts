export type Repository = {
  id: string;
  name: string;
  remoteUrl: string;
  status: string;
  lastIndexedAt: string | null;
  repositoryBytes: number;
  chunkCount: number;
  indexingError: string | null;
};

export type SearchResult = {
  chunkId: string;
  filePath: string;
  language: string;
  startLine: number;
  endLine: number;
  content: string;
  score: number;
};

export type ArchitectureComponent = {
  id: string;
  filePath: string;
  componentType: string;
  name: string;
  metadata: Record<string, unknown>;
};

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const response = await fetch(path, {
    headers: { "Content-Type": "application/json", ...(options?.headers ?? {}) },
    ...options
  });
  if (!response.ok) {
    const body = await response.json().catch(() => ({ detail: response.statusText }));
    throw new Error(body.detail ?? response.statusText);
  }
  return response.json();
}

export const api = {
  listRepositories: () => request<Repository[]>("/repositories"),
  createRepository: (remoteUrl: string) =>
    request<Repository>("/repositories", { method: "POST", body: JSON.stringify({ remoteUrl }) }),
  triggerIndex: (repositoryId: string) =>
    request<Repository>(`/repositories/${repositoryId}/index`, { method: "POST" }),
  architecture: (repositoryId: string) =>
    request<ArchitectureComponent[]>(`/repositories/${repositoryId}/architecture`),
  search: (repositoryId: string, query: string, topK = 8) =>
    request<{ results: SearchResult[] }>("/search", {
      method: "POST",
      body: JSON.stringify({ repositoryId, query, topK })
    }),
  ask: (repositoryId: string, question: string) =>
    request<{ answer: string; citations: SearchResult[] }>("/qa", {
      method: "POST",
      body: JSON.stringify({ repositoryId, question })
    })
};
