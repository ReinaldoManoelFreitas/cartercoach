package com.cartercoach.tv.server

/**
 * Página simples servida pela TV para o celular: tirar/enviar as 3 fotos e, opcionalmente,
 * colar a chave da API. As fotos são reduzidas no próprio celular antes do envio.
 * Nenhum script ou recurso externo é carregado.
 */
object PaginaCelular {

    fun html(token: String): String = """
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Carter Coach - fotos</title>
<style>
  body { font-family: system-ui, sans-serif; background:#101418; color:#eef; margin:0; padding:16px; }
  h1 { font-size:1.4em; color:#7be0a8; }
  .card { background:#1c2329; border-radius:12px; padding:14px; margin:12px 0; }
  label.botao { display:block; background:#2f6f4f; color:#fff; text-align:center; padding:16px; border-radius:10px; font-size:1.1em; }
  input[type=file] { display:none; }
  .status { margin-top:8px; font-size:.95em; color:#bcd; }
  .aviso { font-size:.9em; color:#fc9; }
  input[type=password] { width:100%; padding:12px; font-size:1em; border-radius:8px; border:0; box-sizing:border-box; }
  button { margin-top:8px; width:100%; padding:14px; font-size:1em; border:0; border-radius:10px; background:#3a4a8a; color:#fff; }
</style>
</head>
<body>
<h1>Carter Coach - avaliação por fotos</h1>
<p class="aviso">Use roupa justa, corpo inteiro no quadro, boa luz e fundo liso. As fotos vão só para a sua TV
e, na análise, para a API do Claude. A análise é uma estimativa visual, não um diagnóstico médico.</p>

${cartao("frente", "1. Frente", "De frente, braços levemente afastados do corpo.")}
${cartao("lateral", "2. Lateral", "De lado (perfil direito), braços relaxados.")}
${cartao("costas", "3. Costas", "De costas, pés na largura do quadril.")}

<div class="card">
  <b>Chave da API (opcional)</b>
  <p class="status">Cole aqui a chave da API do Claude para não precisar digitar na TV. Ela fica guardada criptografada na TV.</p>
  <input type="password" id="chave" autocomplete="off" placeholder="sk-ant-...">
  <button onclick="enviarChave()">Enviar chave para a TV</button>
  <div class="status" id="st-chave"></div>
</div>

<script>
const T = "$token";
const MAX = 1568;

function reduzir(file) {
  return new Promise((ok, erro) => {
    const img = new Image();
    img.onload = () => {
      const k = Math.min(1, MAX / Math.max(img.naturalWidth, img.naturalHeight));
      const c = document.createElement("canvas");
      c.width = Math.round(img.naturalWidth * k);
      c.height = Math.round(img.naturalHeight * k);
      c.getContext("2d").drawImage(img, 0, 0, c.width, c.height);
      c.toBlob(b => b ? ok(b) : erro(new Error("falha ao converter")), "image/jpeg", 0.85);
      URL.revokeObjectURL(img.src);
    };
    img.onerror = () => erro(new Error("arquivo não é imagem"));
    img.src = URL.createObjectURL(file);
  });
}

async function enviar(pose, input) {
  const st = document.getElementById("st-" + pose);
  const f = input.files[0];
  if (!f) return;
  st.textContent = "Preparando...";
  try {
    const blob = await reduzir(f);
    st.textContent = "Enviando para a TV...";
    const r = await fetch("/foto/" + pose + "?t=" + T, { method: "POST", headers: { "Content-Type": "image/jpeg" }, body: blob });
    st.textContent = r.ok ? "✔ Recebida pela TV" : "Erro: " + await r.text();
  } catch (e) {
    st.textContent = "Erro: " + e.message;
  }
}

async function enviarChave() {
  const st = document.getElementById("st-chave");
  const v = document.getElementById("chave").value.trim();
  if (!v) { st.textContent = "Cole a chave primeiro."; return; }
  const r = await fetch("/chave?t=" + T, { method: "POST", headers: { "Content-Type": "text/plain" }, body: v });
  st.textContent = r.ok ? "✔ Chave salva na TV" : "Erro: " + await r.text();
  if (r.ok) document.getElementById("chave").value = "";
}
</script>
</body>
</html>
""".trimIndent()

    private fun cartao(pose: String, titulo: String, dica: String) = """
<div class="card">
  <b>$titulo</b>
  <p class="status">$dica</p>
  <label class="botao" for="in-$pose">Tirar ou escolher foto</label>
  <input type="file" id="in-$pose" accept="image/*" capture="environment" onchange="enviar('$pose', this)">
  <div class="status" id="st-$pose"></div>
</div>
"""
}
