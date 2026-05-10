import { useEffect, useMemo, useState } from "react";
import type React from "react";
import { Activity, Boxes, Database, GitBranch, MessageSquare, Search, ServerCog } from "lucide-react";
import { api, ArchitectureComponent, Repository, SearchResult } from "./lib/api";

type View = "repositories" | "details" | "search" | "qa" | "status";

export function App() {
  const [repositories, setRepositories] = useState<Repository[]>([]);
  const [selectedId, setSelectedId] = useState<string>("");
  const [view, setView] = useState<View>("repositories");
  const selected = useMemo(() => repositories.find((repo) => repo.id === selectedId) ?? repositories[0], [repositories, selectedId]);

  async function refresh() {
    const repos = await api.listRepositories();
    setRepositories(repos);
    if (!selectedId && repos.length > 0) setSelectedId(repos[0].id);
  }

  useEffect(() => {
    refresh().catch(console.error);
    const timer = window.setInterval(() => refresh().catch(console.error), 5000);
    return () => window.clearInterval(timer);
  }, []);

  return (
    <main className="min-h-screen bg-mist text-ink">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl flex-col gap-4 px-5 py-4 md:flex-row md:items-center md:justify-between">
          <div>
            <h1 className="text-xl font-semibold">AI Repository Intelligence</h1>
            <p className="text-sm text-steel">Repository indexing, semantic search, grounded Q&A, and Spring architecture insight.</p>
          </div>
          <select
            className="h-10 min-w-72 rounded-md border border-slate-300 bg-white px-3 text-sm"
            value={selected?.id ?? ""}
            onChange={(event) => setSelectedId(event.target.value)}
          >
            {repositories.length === 0 && <option>No repositories indexed</option>}
            {repositories.map((repo) => (
              <option key={repo.id} value={repo.id}>{repo.name}</option>
            ))}
          </select>
        </div>
      </header>

      <div className="mx-auto grid max-w-7xl grid-cols-1 gap-5 px-5 py-5 lg:grid-cols-[220px_1fr]">
        <nav className="flex gap-2 overflow-x-auto lg:flex-col">
          <NavButton icon={<Database size={18} />} label="Repositories" active={view === "repositories"} onClick={() => setView("repositories")} />
          <NavButton icon={<Boxes size={18} />} label="Details" active={view === "details"} onClick={() => setView("details")} />
          <NavButton icon={<Search size={18} />} label="Search" active={view === "search"} onClick={() => setView("search")} />
          <NavButton icon={<MessageSquare size={18} />} label="Q&A" active={view === "qa"} onClick={() => setView("qa")} />
          <NavButton icon={<Activity size={18} />} label="Status" active={view === "status"} onClick={() => setView("status")} />
        </nav>

        <section>
          {view === "repositories" && <RepositoryList repositories={repositories} onRefresh={refresh} onSelect={(id) => { setSelectedId(id); setView("details"); }} />}
          {view === "details" && <RepositoryDetails repository={selected} />}
          {view === "search" && <SearchPanel repository={selected} />}
          {view === "qa" && <QaPanel repository={selected} />}
          {view === "status" && <StatusPanel repositories={repositories} />}
        </section>
      </div>
    </main>
  );
}

function NavButton({ icon, label, active, onClick }: { icon: React.ReactNode; label: string; active: boolean; onClick: () => void }) {
  return (
    <button className={`flex h-10 shrink-0 items-center gap-2 rounded-md px-3 text-sm ${active ? "bg-ink text-white" : "bg-white text-ink hover:bg-slate-50"}`} onClick={onClick}>
      {icon}
      {label}
    </button>
  );
}

function RepositoryList({ repositories, onRefresh, onSelect }: { repositories: Repository[]; onRefresh: () => Promise<void>; onSelect: (id: string) => void }) {
  const [remoteUrl, setRemoteUrl] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function createRepository() {
    setBusy(true);
    setError("");
    try {
      const repository = await api.createRepository(remoteUrl);
      setRemoteUrl("");
      await onRefresh();
      onSelect(repository.id);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to create repository");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 rounded-md border border-slate-200 bg-white p-4 md:flex-row">
        <input
          className="h-10 flex-1 rounded-md border border-slate-300 px-3 text-sm"
          placeholder="https://github.com/org/repo.git"
          value={remoteUrl}
          onChange={(event) => setRemoteUrl(event.target.value)}
        />
        <button className="inline-flex h-10 items-center gap-2 rounded-md bg-moss px-4 text-sm font-medium text-white disabled:opacity-60" disabled={busy || !remoteUrl} onClick={createRepository}>
          <GitBranch size={18} />
          Add repository
        </button>
      </div>
      {error && <p className="rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-700">{error}</p>}
      <div className="grid gap-3">
        {repositories.map((repo) => (
          <button key={repo.id} className="rounded-md border border-slate-200 bg-white p-4 text-left hover:border-moss" onClick={() => onSelect(repo.id)}>
            <div className="flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
              <div>
                <h2 className="font-semibold">{repo.name}</h2>
                <p className="break-all text-sm text-steel">{repo.remoteUrl}</p>
              </div>
              <StatusBadge status={repo.status} />
            </div>
          </button>
        ))}
      </div>
    </div>
  );
}

function RepositoryDetails({ repository }: { repository?: Repository }) {
  const [architecture, setArchitecture] = useState<ArchitectureComponent[]>([]);
  const [message, setMessage] = useState("");
  useEffect(() => {
    if (repository) api.architecture(repository.id).then(setArchitecture).catch(console.error);
  }, [repository?.id]);
  if (!repository) return <EmptyState />;
  return (
    <div className="space-y-5">
      <RepositorySummary repository={repository} />
      <div className="flex items-center justify-between rounded-md border border-slate-200 bg-white p-4">
        <p className="break-all text-sm text-steel">{repository.remoteUrl}</p>
        <button
          className="ml-4 inline-flex h-10 shrink-0 items-center gap-2 rounded-md bg-moss px-4 text-sm font-medium text-white"
          onClick={async () => {
            await api.triggerIndex(repository.id);
            setMessage("Indexing started");
          }}
        >
          <Activity size={18} />
          Re-index
        </button>
      </div>
      {message && <p className="rounded-md border border-green-200 bg-green-50 p-3 text-sm text-green-700">{message}</p>}
      <div className="rounded-md border border-slate-200 bg-white p-4">
        <div className="mb-3 flex items-center gap-2">
          <ServerCog size={18} />
          <h2 className="font-semibold">Architecture Inventory</h2>
        </div>
        <div className="grid gap-3">
          {architecture.map((item) => (
            <div key={item.id} className="border-b border-slate-100 pb-3 last:border-0 last:pb-0">
              <div className="flex items-center justify-between gap-3">
                <span className="font-medium">{item.name}</span>
                <span className="rounded bg-slate-100 px-2 py-1 text-xs uppercase tracking-wide text-steel">{item.componentType}</span>
              </div>
              <p className="mt-1 break-all text-sm text-steel">{item.filePath}</p>
              <pre className="mt-2 overflow-auto rounded bg-slate-50 p-2 text-xs">{JSON.stringify(item.metadata, null, 2)}</pre>
            </div>
          ))}
          {architecture.length === 0 && <p className="text-sm text-steel">No architecture components indexed yet.</p>}
        </div>
      </div>
    </div>
  );
}

function SearchPanel({ repository }: { repository?: Repository }) {
  const [query, setQuery] = useState("How does authentication work?");
  const [results, setResults] = useState<SearchResult[]>([]);
  async function run() {
    if (!repository) return;
    const response = await api.search(repository.id, query);
    setResults(response.results);
  }
  return <RetrievalPanel repository={repository} query={query} setQuery={setQuery} onRun={run} buttonLabel="Search" results={results} />;
}

function QaPanel({ repository }: { repository?: Repository }) {
  const [query, setQuery] = useState("Explain the API surface and cite files.");
  const [answer, setAnswer] = useState("");
  const [results, setResults] = useState<SearchResult[]>([]);
  async function run() {
    if (!repository) return;
    const response = await api.ask(repository.id, query);
    setAnswer(response.answer);
    setResults(response.citations);
  }
  return (
    <div className="space-y-4">
      <RetrievalControls repository={repository} query={query} setQuery={setQuery} onRun={run} buttonLabel="Ask" />
      {answer && <div className="rounded-md border border-slate-200 bg-white p-4 whitespace-pre-wrap text-sm leading-6">{answer}</div>}
      <ResultList results={results} />
    </div>
  );
}

function RetrievalPanel({ repository, query, setQuery, onRun, buttonLabel, results }: { repository?: Repository; query: string; setQuery: (value: string) => void; onRun: () => Promise<void>; buttonLabel: string; results: SearchResult[] }) {
  return (
    <div className="space-y-4">
      <RetrievalControls repository={repository} query={query} setQuery={setQuery} onRun={onRun} buttonLabel={buttonLabel} />
      <ResultList results={results} />
    </div>
  );
}

function RetrievalControls({ repository, query, setQuery, onRun, buttonLabel }: { repository?: Repository; query: string; setQuery: (value: string) => void; onRun: () => Promise<void>; buttonLabel: string }) {
  const [busy, setBusy] = useState(false);
  return (
    <div className="flex flex-col gap-3 rounded-md border border-slate-200 bg-white p-4">
      <textarea className="min-h-24 rounded-md border border-slate-300 p-3 text-sm" value={query} onChange={(event) => setQuery(event.target.value)} />
      <button className="inline-flex h-10 w-fit items-center gap-2 rounded-md bg-ink px-4 text-sm font-medium text-white disabled:opacity-60" disabled={!repository || busy} onClick={async () => { setBusy(true); await onRun().finally(() => setBusy(false)); }}>
        <Search size={18} />
        {buttonLabel}
      </button>
    </div>
  );
}

function ResultList({ results }: { results: SearchResult[] }) {
  return (
    <div className="grid gap-3">
      {results.map((result) => (
        <article key={result.chunkId} className="rounded-md border border-slate-200 bg-white p-4">
          <div className="mb-2 flex flex-col gap-1 md:flex-row md:items-center md:justify-between">
            <p className="break-all text-sm font-medium">{result.filePath}:{result.startLine}-{result.endLine}</p>
            <span className="text-sm text-rust">score {result.score.toFixed(3)}</span>
          </div>
          <pre className="max-h-72 overflow-auto rounded bg-slate-50 p-3 text-xs leading-5">{result.content}</pre>
        </article>
      ))}
    </div>
  );
}

function StatusPanel({ repositories }: { repositories: Repository[] }) {
  return (
    <div className="rounded-md border border-slate-200 bg-white">
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left">
            <th className="p-3">Repository</th>
            <th className="p-3">Status</th>
            <th className="p-3">Chunks</th>
            <th className="p-3">Size</th>
            <th className="p-3">Last indexed</th>
          </tr>
        </thead>
        <tbody>
          {repositories.map((repo) => (
            <tr key={repo.id} className="border-b border-slate-100 last:border-0">
              <td className="p-3 font-medium">{repo.name}</td>
              <td className="p-3"><StatusBadge status={repo.status} /></td>
              <td className="p-3">{repo.chunkCount}</td>
              <td className="p-3">{formatBytes(repo.repositoryBytes)}</td>
              <td className="p-3">{repo.lastIndexedAt ? new Date(repo.lastIndexedAt).toLocaleString() : "Never"}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function RepositorySummary({ repository }: { repository: Repository }) {
  return (
    <div className="grid gap-3 md:grid-cols-4">
      <Metric label="Status" value={repository.status} />
      <Metric label="Chunks" value={String(repository.chunkCount)} />
      <Metric label="Repository size" value={formatBytes(repository.repositoryBytes)} />
      <Metric label="Last indexed" value={repository.lastIndexedAt ? new Date(repository.lastIndexedAt).toLocaleDateString() : "Never"} />
    </div>
  );
}

function Metric({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-md border border-slate-200 bg-white p-4">
      <p className="text-xs uppercase tracking-wide text-steel">{label}</p>
      <p className="mt-1 truncate text-lg font-semibold">{value}</p>
    </div>
  );
}

function StatusBadge({ status }: { status: string }) {
  const className = status === "INDEXED" ? "bg-green-100 text-green-800" : status === "FAILED" ? "bg-red-100 text-red-800" : "bg-amber-100 text-amber-800";
  return <span className={`w-fit rounded px-2 py-1 text-xs font-medium ${className}`}>{status}</span>;
}

function EmptyState() {
  return <div className="rounded-md border border-slate-200 bg-white p-6 text-sm text-steel">Add a repository to begin indexing.</div>;
}

function formatBytes(value: number) {
  if (!value) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  const index = Math.min(Math.floor(Math.log(value) / Math.log(1024)), units.length - 1);
  return `${(value / Math.pow(1024, index)).toFixed(1)} ${units[index]}`;
}
