import { fetchJsonWithRetry } from "./httpClient.js";

export interface RawFetchedJob {
  externalId: string;
  title: string;
  company: string;
  companySlug: string;
  location: string;
  rawEmploymentType?: string;
  rawDepartment?: string;
  salaryText?: string;
  description: string;
  sourceUrl: string;
  sourceTag: "Greenhouse" | "Lever" | "Ashby" | "Remotive";
  postedAt: Date;
  deadline?: string;
}

interface GreenhouseResponse {
  jobs?: Array<{
    id?: number | string;
    title?: string;
    location?: { name?: string };
    absolute_url?: string;
    updated_at?: string;
    first_published?: string;
    content?: string;
    departments?: Array<{ name?: string }>;
  }>;
}

interface LeverPosting {
  id?: string;
  text?: string;
  hostedUrl?: string;
  createdAt?: number;
  descriptionPlain?: string;
  description?: string;
  workplaceType?: string;
  categories?: {
    location?: string;
    commitment?: string;
    team?: string;
    department?: string;
  };
  salaryRange?: {
    min?: number;
    max?: number;
    currency?: string;
    interval?: string;
  };
}

interface AshbyResponse {
  jobs?: Array<{
    id?: string;
    title?: string;
    location?: string;
    isRemote?: boolean;
    workplaceType?: string;
    employmentType?: string;
    department?: string;
    team?: string;
    jobUrl?: string;
    applyUrl?: string;
    publishedAt?: string;
    descriptionHtml?: string;
    descriptionPlain?: string;
    compensation?: {
      compensationTierSummary?: string;
    };
  }>;
}

interface RemotiveResponse {
  jobs?: Array<{
    id?: number | string;
    title?: string;
    company_name?: string;
    category?: string;
    job_type?: string;
    candidate_required_location?: string;
    salary?: string;
    url?: string;
    publication_date?: string;
    description?: string;
  }>;
}

export async function fetchGreenhouseBoard(
  companyName: string,
  slug: string,
  limit = 40
): Promise<RawFetchedJob[]> {
  const url = `https://boards-api.greenhouse.io/v1/boards/${encodeURIComponent(slug)}/jobs?content=true`;
  const data = await fetchJsonWithRetry<GreenhouseResponse>(url);
  const jobs = Array.isArray(data?.jobs) ? data.jobs.slice(0, limit) : [];

  return jobs
    .filter((j) => j.title && j.absolute_url)
    .map((j) => ({
      externalId: String(j.id ?? j.absolute_url),
      title: j.title!.trim(),
      company: companyName,
      companySlug: slug,
      location: j.location?.name?.trim() || "Remote",
      rawDepartment: j.departments?.map((d) => d.name).filter(Boolean).join(", "),
      description: j.content ?? "",
      sourceUrl: j.absolute_url!.trim(),
      sourceTag: "Greenhouse" as const,
      postedAt: j.first_published || j.updated_at ? new Date(j.first_published || j.updated_at!) : new Date()
    }));
}

export async function fetchLeverBoard(
  companyName: string,
  slug: string,
  limit = 40
): Promise<RawFetchedJob[]> {
  const url = `https://api.lever.co/v0/postings/${encodeURIComponent(slug)}?mode=json`;
  const data = await fetchJsonWithRetry<LeverPosting[]>(url);
  const jobs = Array.isArray(data) ? data.slice(0, limit) : [];

  return jobs
    .filter((j) => j.text && j.hostedUrl)
    .map((j) => {
      const sr = j.salaryRange;
      const salaryText =
        sr?.min && sr?.max
          ? `${sr.currency ?? "USD"} ${sr.min}-${sr.max} ${sr.interval ?? "year"}`
          : "";
      const loc = j.categories?.location?.trim() || j.workplaceType || "Remote";
      return {
        externalId: String(j.id ?? j.hostedUrl),
        title: j.text!.trim(),
        company: companyName,
        companySlug: slug,
        location: loc,
        rawEmploymentType: j.categories?.commitment,
        rawDepartment: [j.categories?.department, j.categories?.team].filter(Boolean).join(", "),
        salaryText,
        description: j.descriptionPlain || j.description || "",
        sourceUrl: j.hostedUrl!.trim(),
        sourceTag: "Lever" as const,
        postedAt: j.createdAt ? new Date(j.createdAt) : new Date()
      };
    });
}

export async function fetchAshbyBoard(
  companyName: string,
  slug: string,
  limit = 40
): Promise<RawFetchedJob[]> {
  const url = `https://api.ashbyhq.com/posting-api/job-board/${encodeURIComponent(slug)}`;
  const data = await fetchJsonWithRetry<AshbyResponse>(url);
  const jobs = Array.isArray(data?.jobs) ? data.jobs.slice(0, limit) : [];

  return jobs
    .filter((j) => j.title && (j.jobUrl || j.applyUrl))
    .map((j) => {
      const loc = j.isRemote
        ? `Remote${j.location ? ` (${j.location})` : ""}`
        : j.location?.trim() || j.workplaceType || "Remote";
      return {
        externalId: String(j.id ?? j.jobUrl ?? j.applyUrl),
        title: j.title!.trim(),
        company: companyName,
        companySlug: slug,
        location: loc,
        rawEmploymentType: j.employmentType,
        rawDepartment: [j.department, j.team].filter(Boolean).join(", "),
        salaryText: j.compensation?.compensationTierSummary?.trim() || "",
        description: j.descriptionPlain || j.descriptionHtml || "",
        sourceUrl: (j.jobUrl || j.applyUrl)!.trim(),
        sourceTag: "Ashby" as const,
        postedAt: j.publishedAt ? new Date(j.publishedAt) : new Date()
      };
    });
}

export async function fetchRemotiveJobs(limit = 50): Promise<RawFetchedJob[]> {
  const url = `https://remotive.com/api/remote-jobs?limit=${Math.min(Math.max(limit, 1), 100)}`;
  const data = await fetchJsonWithRetry<RemotiveResponse>(url, { timeoutMs: 12_000 });
  const jobs = Array.isArray(data?.jobs) ? data.jobs.slice(0, limit) : [];

  return jobs
    .filter((j) => j.title && j.url && j.company_name)
    .map((j) => ({
      externalId: String(j.id ?? j.url),
      title: j.title!.trim(),
      company: j.company_name!.trim(),
      companySlug: j.company_name!.toLowerCase().replace(/[^a-z0-9]+/g, ""),
      location: j.candidate_required_location?.trim()
        ? `Remote (${j.candidate_required_location.trim()})`
        : "Remote",
      rawEmploymentType: j.job_type,
      rawDepartment: j.category,
      salaryText: j.salary?.trim() || "",
      description: j.description ?? "",
      sourceUrl: j.url!.trim(),
      sourceTag: "Remotive" as const,
      postedAt: j.publication_date ? new Date(j.publication_date) : new Date()
    }));
}
