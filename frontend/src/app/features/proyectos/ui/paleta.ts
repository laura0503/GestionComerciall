// colores de ejemplo hasta que cada proyecto tenga los suyos
const PALETAS = [
  { pared: '#c9cdb4', suelo: '#b98d62', muebles: '#5f6b45', detalles: '#d99a6c', papel: '#f8ecc4' },
  { pared: '#ecd9a8', suelo: '#b98d62', muebles: '#2f5d62', detalles: '#d9734e', papel: '#f3dbe3' },
  { pared: '#3f5468', suelo: '#a87b55', muebles: '#c96f45', detalles: '#e9c27a', papel: '#dce9f2' },
  { pared: '#e7b9a5', suelo: '#c49a6c', muebles: '#6b2d47', detalles: '#e9b23f', papel: '#f7f4ef' },
];

// el mismo proyecto sale siempre con los mismos colores (en el pósit y en su ficha)
export function paletaDe(id: number) {
  return PALETAS[id % PALETAS.length];
}
