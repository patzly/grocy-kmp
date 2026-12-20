# Product databases

New products filled in from open databases by their barcode. Off until the user turns a database
on (Behavior settings), because the barcode then leaves the device.

- Open Food Facts, Open Beauty Facts, Open Pet Food Facts and Open Products Facts, all with the
  same API and worldwide data, asked in this order until one knows the code. Only retail codes of 8
  to 14 digits are sent, so grocycodes and own codes never leave the device; nothing but the code
  and no credentials.
- 15 reads per minute per user, so only an explicit lookup asks. All four send CORS headers, so the
  web app works the same. Data under the ODbL, pictures under CC BY-SA, said in the settings.
- Other databases are left out: those seen so far need an account or key, or allow only their own
  site.

## When and what

- "Add as new product and prefill barcode" looks up at once; a new product's form offers "Look up
  barcode" while a database is on.
- Only what is still empty is filled in: the name (in the app's language; with "Brand in product
  name" the brand before it), the picture (only from the database's own host), energy per stock
  unit (by the unit's name, else one package), the description with what Grocy has no field for
  (brand, package, ingredients, nutrients), and product group and store only where the user has
  one of the same name.
- Location and units cannot come from a database. The form says where the values came from and
  asks to check them.
