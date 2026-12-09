/**
 * Tambahkan fungsi doPost(e) ini ke bagian paling bawah file .gs Anda
 * di Google Apps Script (jangan hapus fungsi doGet(e) atau apiDispatch yang sudah ada).
 *
 * Jika di file .gs Anda sudah ada fungsi doPost(e), ganti fungsi doPost(e) lama
 * dengan kode di bawah ini.
 */
function doPost(e) {
  try {
    var raw = (e && e.postData && e.postData.contents) ? e.postData.contents : "{}";
    var body = JSON.parse(raw);
    var action = body && body.action ? String(body.action) : "";
    var payload = body && body.payload ? body.payload : {};

    var result = apiDispatch(action, payload);

    return ContentService
      .createTextOutput(JSON.stringify(result || { ok: true }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({
        ok: false,
        error: err && err.message ? err.message : String(err)
      }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}
