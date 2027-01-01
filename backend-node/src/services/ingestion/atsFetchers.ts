import { env } from "../../config/env.js";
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
  sourceTag: "Greenhouse" | "Lever" | "Ashby" | "Remotive" | "Arbeitnow" | "Adzuna" | "JSearch";
  postedAt: Date;
  deadline?: string;
}

export const INDIA_ROLE_CITY_BUCKETS: ReadonlyArray<{ role: string; city: string }> = [
  { role: "software developer intern", city: "bangalore" },
  { role: "android developer fresher", city: "bangalore" },
  { role: "full stack developer intern", city: "delhi" },
  { role: "backend engineer fresher", city: "hyderabad" },
  { role: "data analyst intern", city: "mumbai" },
  { role: "product management intern", city: "pune" },
  { role: "software engineer fresher", city: "gurgaon" },
  { role: "frontend developer intern", city: "noida" }
];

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

interface ArbeitnowResponse {
  data?: Array<{
    slug?: string;
    company_name?: string;
    title?: string;
    description?: string;
    remote?: boolean;
    url?: string;
    tags?: string[];
    job_types?: string[];
    location?: string;
    created_at?: number;
  }>;
}

interface AdzunaResponse {
  results?: Array<{
    id?: string | number;
    title?: string;
    description?: string;
    redirect_url?: string;
    created?: string;
    salary_min?: number;
    salary_max?: number;
    contract_time?: string;
    contract_type?: string;
    company?: { display_name?: string };
    location?: { display_name?: string };
    category?: { label?: string };
  }>;
}

interface JSearchResponse {
  data?: Array<{
    job_id?: string;
    job_title?: string;
    employer_name?: string;
    job_apply_link?: string;
    job_description?: string;
    job_employment_type?: string;
    job_city?: string;
    job_state?: string;
    job_country?: string;
    job_is_remote?: boolean;
    job_posted_at_datetime_utc?: string;
    job_min_salary?: number;
    job_max_salary?: number;
    job_salary_currency?: string;
    job_salary_period?: string;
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

export async function fetchArbeitnowJobs(limit = 60): Promise<RawFetchedJob[]> {
  const url = "https://www.arbeitnow.com/api/job-board-api";
  const data = await fetchJsonWithRetry<ArbeitnowResponse>(url, { timeoutMs: 12_000 });
  const jobs = Array.isArray(data?.data) ? data.data.slice(0, limit) : [];

  return jobs
    .filter((j) => j.title && j.url && j.company_name)
    .map((j) => {
      const loc = j.remote
        ? `Remote${j.location ? ` (${j.location})` : ""}`
        : j.location?.trim() || "Remote";
      return {
        externalId: String(j.slug ?? j.url),
        title: j.title!.trim(),
        company: j.company_name!.trim(),
        companySlug: j.company_name!.toLowerCase().replace(/[^a-z0-9]+/g, ""),
        location: loc,
        rawEmploymentType: j.job_types?.join(", "),
        rawDepartment: j.tags?.slice(0, 4).join(", "),
        salaryText: "",
        description: j.description ?? "",
        sourceUrl: j.url!.trim(),
        sourceTag: "Arbeitnow" as const,
        postedAt: j.created_at ? new Date(j.created_at * 1000) : new Date()
      };
    });
}

export async function fetchAdzunaIndiaJobs(
  roleQuery: string,
  cityQuery: string,
  limit = 20
): Promise<RawFetchedJob[]> {
  const appId = env.ADZUNA_APP_ID.trim();
  const appKey = env.ADZUNA_APP_KEY.trim();
  if (!appId || !appKey) return [];

  const url = `https://api.adzuna.com/v1/api/jobs/in/search/1?app_id=${encodeURIComponent(
    appId
  )}&app_key=${encodeURIComponent(appKey)}&results_per_page=${Math.min(limit, 50)}&what=${encodeURIComponent(
    roleQuery
  )}&where=${encodeURIComponent(cityQuery)}&content-type=application/json`;

  const data = await fetchJsonWithRetry<AdzunaResponse>(url, { timeoutMs: 12_000 });
  const results = Array.isArray(data?.results) ? data.results : [];

  return results
    .filter((j) => j.title && j.redirect_url)
    .map((j) => {
      const company = j.company?.display_name?.trim() || "India Employer";
      const salaryText =
        j.salary_min && j.salary_max
          ? `INR ${Math.round(j.salary_min)}-${Math.round(j.salary_max)} year`
          : "";
      return {
        externalId: String(j.id ?? j.redirect_url),
        title: j.title!.trim(),
        company,
        companySlug: company.toLowerCase().replace(/[^a-z0-9]+/g, ""),
        location: j.location?.display_name?.trim() || `${cityQuery}, India`,
        rawEmploymentType: [j.contract_type, j.contract_time].filter(Boolean).join(" "),
        rawDepartment: j.category?.label,
        salaryText,
        description: j.description ?? "",
        sourceUrl: j.redirect_url!.trim(),
        sourceTag: "Adzuna" as const,
        postedAt: j.created ? new Date(j.created) : new Date()
      };
    });
}

export async function fetchJSearchJobs(
  roleQuery: string,
  cityQuery: string,
  limit = 15
): Promise<RawFetchedJob[]> {
  const apiKey = env.JSEARCH_API_KEY.trim();
  if (!apiKey) return [];

  const query = `${roleQuery} in ${cityQuery} India`;
  const url = `https://jsearch.p.rapidapi.com/search?query=${encodeURIComponent(
    query
  )}&page=1&num_pages=1&date_posted=week`;

  const res = await fetch(url, {
    method: "GET",
    signal: AbortSignal.timeout(12_000),
    headers: {
      "X-RapidAPI-Key": apiKey,
      "X-RapidAPI-Host": "jsearch.p.rapidapi.com",
      Accept: "application/json"
    }
  });
  if (!res.ok) {
    throw new Error(`HTTP ${res.status} from JSearch`);
  }
  const json = (await res.json()) as JSearchResponse;
  const rows = Array.isArray(json?.data) ? json.data.slice(0, limit) : [];

  return rows
    .filter((j) => j.job_title && j.job_apply_link && j.employer_name)
    .map((j) => {
      const locParts = [j.job_city, j.job_state, j.job_country].filter(Boolean);
      const location = j.job_is_remote
        ? `Remote${locParts.length ? ` (${locParts.join(", ")})` : " (India)"}`
        : locParts.join(", ") || `${cityQuery}, India`;
      const salaryText =
        j.job_min_salary && j.job_max_salary
          ? `${j.job_salary_currency || "INR"} ${j.job_min_salary}-${j.job_max_salary} ${j.job_salary_period || "year"}`
          : "";
      return {
        externalId: String(j.job_id ?? j.job_apply_link),
        title: j.job_title!.trim(),
        company: j.employer_name!.trim(),
        companySlug: j.employer_name!.toLowerCase().replace(/[^a-z0-9]+/g, ""),
        location,
        rawEmploymentType: j.job_employment_type,
        salaryText,
        description: j.job_description ?? "",
        sourceUrl: j.job_apply_link!.trim(),
        sourceTag: "JSearch" as const,
        postedAt: j.job_posted_at_datetime_utc ? new Date(j.job_posted_at_datetime_utc) : new Date()
      };
    });
}
