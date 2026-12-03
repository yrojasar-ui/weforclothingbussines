const API_PRENDAS = "/api/v1/catalogo/prendas";
const colones = new Intl.NumberFormat("es-CR", {
  style: "currency",
  currency: "CRC",
  maximumFractionDigits: 0,
});

const catalogo = document.querySelector("#catalogo");
const productos = document.querySelector("#productos");
const botones = [...document.querySelectorAll("[data-style]")];
const tipo = document.querySelector("#tipo");
const resultados = document.querySelector("#resultados");
const mensajeCargando = document.querySelector("#cargando");
const mensajeVacio = document.querySelector("#sin-resultados");
const mensajeError = document.querySelector("#error-catalogo");
const botonReintentar = document.querySelector("#reintentar");
const detalle = document.querySelector("#detalle");
const detalleImagen = document.querySelector("#detalle-imagen");
const detalleEstilo = document.querySelector("#detalle-estilo");
const detalleNombre = document.querySelector("#detalle-nombre");
const detalleCargando = document.querySelector("#detalle-cargando");
const detalleDescripcion = document.querySelector("#detalle-descripcion");
const detallePrecio = document.querySelector("#detalle-precio");
const detalleMuestra = document.querySelector("#detalle-muestra");
const detalleError = document.querySelector("#detalle-error");
const botonReintentarDetalle = document.querySelector("#reintentar-detalle");

let estilo = "todos";
let consultaCatalogoId = 0;
let controladorCatalogo = null;
let consultaDetalleId = 0;
let controladorDetalle = null;
let prendaDetalleActual = null;

function construirUrlCatalogo() {
  const params = new URLSearchParams();
  if (estilo !== "todos") params.set("estilo", estilo);
  if (tipo.value !== "todos") params.set("tipo", tipo.value);
  const query = params.toString();
  return query ? `${API_PRENDAS}?${query}` : API_PRENDAS;
}

function actualizarEstadoCatalogo(estado, cantidad = 0) {
  catalogo.setAttribute("aria-busy", String(estado === "cargando"));
  mensajeCargando.hidden = estado !== "cargando";
  productos.hidden = estado !== "resultados";
  mensajeVacio.hidden = estado !== "vacio";
  mensajeError.hidden = estado !== "error";

  if (estado === "cargando") {
    resultados.textContent = "Cargando prendas";
  } else if (estado === "resultados") {
    resultados.textContent = cantidad === 1 ? "1 prenda" : `${cantidad} prendas`;
  } else if (estado === "vacio") {
    resultados.textContent = "0 prendas";
  } else {
    resultados.textContent = "Error al cargar el catálogo";
  }
}

function crearTarjeta(prenda) {
  const articulo = document.createElement("article");
  articulo.className = "product";

  const boton = document.createElement("button");
  boton.type = "button";
  boton.className = "product-button";
  boton.setAttribute("aria-labelledby", prenda.slug);
  boton.setAttribute("aria-haspopup", "dialog");
  boton.innerHTML = '<span class="product-image"><img alt="" width="591" height="887" loading="lazy" decoding="async"><span class="product-style"></span></span><span class="product-info"><span class="product-title"></span><span class="product-price"></span><span class="product-color"></span></span>';

  boton.querySelector("img").src = prenda.imagenUrl;
  boton.querySelector(".product-style").textContent = prenda.estiloEtiqueta;
  const titulo = boton.querySelector(".product-title");
  titulo.id = prenda.slug;
  titulo.textContent = prenda.nombre;
  boton.querySelector(".product-price").textContent = colones.format(prenda.precioCrc);
  boton.querySelector(".product-color").textContent = prenda.color;
  boton.addEventListener("click", () => mostrarDetalle(prenda));

  articulo.append(boton);
  return articulo;
}

function cancelarDetalleEnCurso() {
  consultaDetalleId += 1;
  if (controladorDetalle) {
    controladorDetalle.abort();
    controladorDetalle = null;
  }
  detalle.setAttribute("aria-busy", "false");
}

function mostrarVistaPreviaDetalle(prenda) {
  detalleImagen.src = prenda.imagenUrl;
  detalleImagen.alt = `${prenda.nombre}, color ${prenda.color.toLowerCase()}`;
  detalleEstilo.textContent = prenda.estiloEtiqueta;
  detalleNombre.textContent = prenda.nombre;
  detalleDescripcion.textContent = "";
  detalleDescripcion.hidden = true;
  detallePrecio.textContent = colones.format(prenda.precioCrc);
  detalleMuestra.hidden = true;
  detalleError.hidden = true;
  detalleCargando.hidden = false;
}

function mostrarDetalleCompleto(prenda) {
  detalleImagen.src = prenda.imagenUrl;
  detalleImagen.alt = `${prenda.nombre}, color ${prenda.color.toLowerCase()}`;
  detalleEstilo.textContent = prenda.estiloEtiqueta;
  detalleNombre.textContent = prenda.nombre;
  detalleDescripcion.textContent = prenda.descripcion;
  detalleDescripcion.hidden = false;
  detallePrecio.textContent = colones.format(prenda.precioCrc);
  detalleMuestra.hidden = !prenda.esMuestra;
  detalleCargando.hidden = true;
  detalleError.hidden = true;
}

async function mostrarDetalle(prenda) {
  const idActual = ++consultaDetalleId;
  if (controladorDetalle) controladorDetalle.abort();
  controladorDetalle = new AbortController();
  prendaDetalleActual = prenda;

  mostrarVistaPreviaDetalle(prenda);
  detalle.setAttribute("aria-busy", "true");
  if (!detalle.open) {
    detalle.showModal();
  }

  try {
    const respuesta = await fetch(`${API_PRENDAS}/${encodeURIComponent(prenda.slug)}`, {
      headers: { Accept: "application/json" },
      signal: controladorDetalle.signal,
    });
    if (!respuesta.ok) {
      throw new Error(`Error HTTP ${respuesta.status}`);
    }
    const detallePrenda = await respuesta.json();
    if (idActual !== consultaDetalleId || !detalle.open) return;

    mostrarDetalleCompleto(detallePrenda);
    detalle.setAttribute("aria-busy", "false");
  } catch (error) {
    if (error.name === "AbortError" || idActual !== consultaDetalleId || !detalle.open) return;
    detalleCargando.hidden = true;
    detalleError.hidden = false;
    detalle.setAttribute("aria-busy", "false");
  }
}

async function mostrarCatalogo() {
  const idActual = ++consultaCatalogoId;
  if (controladorCatalogo) controladorCatalogo.abort();
  controladorCatalogo = new AbortController();

  actualizarEstadoCatalogo("cargando");

  try {
    const respuesta = await fetch(construirUrlCatalogo(), {
      headers: { Accept: "application/json" },
      signal: controladorCatalogo.signal,
    });
    if (!respuesta.ok) {
      throw new Error(`Error HTTP ${respuesta.status}`);
    }
    const datos = await respuesta.json();
    if (idActual !== consultaCatalogoId) return;

    const visibles = Array.isArray(datos.items) ? datos.items : [];
    productos.replaceChildren(...visibles.map(crearTarjeta));
    actualizarEstadoCatalogo(visibles.length > 0 ? "resultados" : "vacio", visibles.length);
  } catch (error) {
    if (error.name === "AbortError" || idActual !== consultaCatalogoId) return;
    productos.replaceChildren();
    actualizarEstadoCatalogo("error");
  }
}

function elegirEstilo(nuevoEstilo) {
  estilo = nuevoEstilo;
  botones.forEach((boton) => {
    boton.setAttribute("aria-pressed", String(boton.dataset.style === estilo));
  });
  mostrarCatalogo();
}

botones.forEach((boton) => {
  boton.addEventListener("click", () => elegirEstilo(boton.dataset.style));
});
tipo.addEventListener("change", mostrarCatalogo);
document.querySelector("#limpiar").addEventListener("click", () => {
  tipo.value = "todos";
  elegirEstilo("todos");
  botones[0].focus();
});
botonReintentar.addEventListener("click", mostrarCatalogo);
botonReintentarDetalle.addEventListener("click", () => {
  if (prendaDetalleActual) mostrarDetalle(prendaDetalleActual);
});
detalle.addEventListener("click", (evento) => {
  if (evento.target === detalle) detalle.close();
});
detalle.addEventListener("close", () => {
  if (!detalle.open) cancelarDetalleEnCurso();
});

mostrarCatalogo();
