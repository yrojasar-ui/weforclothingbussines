const prendas = [
  {
    id: "washed-tee",
    nombre: "Camiseta Washed",
    estilo: "vintage",
    tipo: "camiseta",
    color: "Carbón",
    precio: 10500,
    imagen: "assets/washed-tee.webp",
    descripcion: "Camiseta de corte holgado con un acabado desgastado en tono carbón.",
  },
  {
    id: "cargo-utility",
    nombre: "Cargo Utility",
    estilo: "tendencias",
    tipo: "pantalon",
    color: "Oliva",
    precio: 18500,
    imagen: "assets/cargo-utility.webp",
    descripcion: "Pantalón cargo verde oliva de pierna recta, con bolsillos laterales amplios.",
  },
  {
    id: "hoodie-relax",
    nombre: "Hoodie Relax",
    estilo: "basicos",
    tipo: "sudadera",
    color: "Crema",
    precio: 15900,
    imagen: "assets/hoodie-relax.webp",
    descripcion: "Sudadera en tono crema, con capucha y bolsillo frontal.",
  },
];

const estilos = { vintage: "Vintage", basicos: "Básicos", tendencias: "Tendencias" };
const colones = new Intl.NumberFormat("es-CR", {
  style: "currency",
  currency: "CRC",
  maximumFractionDigits: 0,
});

const productos = document.querySelector("#productos");
const botones = [...document.querySelectorAll("[data-style]")];
const tipo = document.querySelector("#tipo");
const resultados = document.querySelector("#resultados");
const mensajeVacio = document.querySelector("#sin-resultados");
const detalle = document.querySelector("#detalle");
const detalleImagen = document.querySelector("#detalle-imagen");
const detalleEstilo = document.querySelector("#detalle-estilo");
const detalleNombre = document.querySelector("#detalle-nombre");
const detalleDescripcion = document.querySelector("#detalle-descripcion");
const detallePrecio = document.querySelector("#detalle-precio");

let estilo = "todos";

function crearTarjeta(prenda) {
  const articulo = document.createElement("article");
  articulo.className = "product";

  const boton = document.createElement("button");
  boton.type = "button";
  boton.className = "product-button";
  boton.setAttribute("aria-labelledby", prenda.id);
  boton.setAttribute("aria-haspopup", "dialog");
  boton.innerHTML = '<span class="product-image"><img alt="" width="591" height="887" loading="lazy" decoding="async"><span class="product-style"></span></span><span class="product-info"><span class="product-title"></span><span class="product-price"></span><span class="product-color"></span></span>';

  boton.querySelector("img").src = prenda.imagen;
  boton.querySelector(".product-style").textContent = estilos[prenda.estilo];
  const titulo = boton.querySelector(".product-title");
  titulo.id = prenda.id;
  titulo.textContent = prenda.nombre;
  boton.querySelector(".product-price").textContent = colones.format(prenda.precio);
  boton.querySelector(".product-color").textContent = prenda.color;
  boton.addEventListener("click", () => mostrarDetalle(prenda));

  articulo.append(boton);
  return articulo;
}

function mostrarDetalle(prenda) {
  detalleImagen.src = prenda.imagen;
  detalleImagen.alt = `${prenda.nombre}, color ${prenda.color.toLowerCase()}`;
  detalleEstilo.textContent = estilos[prenda.estilo];
  detalleNombre.textContent = prenda.nombre;
  detalleDescripcion.textContent = prenda.descripcion;
  detallePrecio.textContent = colones.format(prenda.precio);
  detalle.showModal();
}

function mostrarCatalogo() {
  const visibles = prendas.filter((prenda) =>
    (estilo === "todos" || prenda.estilo === estilo) &&
    (tipo.value === "todos" || prenda.tipo === tipo.value)
  );

  productos.replaceChildren(...visibles.map(crearTarjeta));
  mensajeVacio.hidden = visibles.length > 0;
  productos.hidden = visibles.length === 0;
  resultados.textContent = visibles.length === 1 ? "1 prenda" : `${visibles.length} prendas`;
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
detalle.addEventListener("click", (evento) => {
  if (evento.target === detalle) detalle.close();
});

mostrarCatalogo();
