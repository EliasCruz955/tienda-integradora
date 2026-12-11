const express = require("express");
const app = express();

const PORT = process.env.PORT || 3001;

app.use(express.json());

const DESCUENTOS = {
  electronica: 12,
  ropa: 18,
  deportes: 15,
  hogar: 8,
  accesorios: 5
};

app.get("/", (req, res) => {
  res.json({
    servicio: "Descuentos de tienda",
    estado: "ok"
  });
});

app.get("/api/descuento", (req, res) => {

  const precio = Number(req.query.precio);

  const categoria = String(
      req.query.categoria || ""
  ).trim();

  if (
      !req.query.precio ||
      !Number.isFinite(precio) ||
      precio <= 0 ||
      categoria === ""
  ) {
    return res.status(400).json({
      message: "Precio o categoria incorrectos"
    });
  }

  const clave = categoria
      .toLowerCase()
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "");

  const porcentaje = Object.hasOwn(
      DESCUENTOS, clave
  ) ? DESCUENTOS[clave] : 0;

  const precioFinal = Math.round(
      precio * (1 - porcentaje / 100) * 100
  ) / 100;

  res.json({
    precio,
    categoria,
    porcentaje,
    precioFinal
  });
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(
      "Servicio de descuentos iniciado en " + PORT
  );
});