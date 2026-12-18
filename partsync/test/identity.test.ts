import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { partsyncIdentity } from "../lib/identity";

describe("phone discovery", () => {
  it("names this PartSync for the Android app", () => {
    assert.deepEqual(partsyncIdentity("Workshop"), {
      app: "partsync",
      name: "Workshop",
    });
  });

  it("falls back when the site name is blank", () => {
    assert.equal(partsyncIdentity("  ").name, "PartSync");
  });
});
