Deno.serve(async () => new Response(JSON.stringify({ app: "Metots", ok: true }), { headers: { "content-type": "application/json" } }));
