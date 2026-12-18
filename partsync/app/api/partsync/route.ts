import { connection } from "next/server";
import { PARTSYNC_HEADER, partsyncIdentity } from "@/lib/identity";
import { liveDb } from "@/lib/live";
import { readSettings } from "@/lib/settings";

export async function GET() {
  await connection();
  const db = await liveDb();
  const name = readSettings(db).values.siteName;
  return Response.json(partsyncIdentity(name), {
    headers: {
      "Cache-Control": "no-store",
      [PARTSYNC_HEADER]: "1",
    },
  });
}
