const BASE = import.meta.env.VITE_API_BASE ?? "";

export async function getJson(path) {
	const res = await fetch(`${BASE}${path}`, { credentials: "include" });
	if (!res.ok) throw new Error(await res.text());
	return res.json();
}
