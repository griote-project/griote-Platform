import { AFRICAN_COUNTRY_CODES, COUNTRIES } from "@/lib/countries"

const names = new Intl.DisplayNames(["fr"], { type: "region" })

/** The flag emoji of an ISO country code, built from its two letters. */
function flagOf(code: string) {
  return [...code.toUpperCase()].map((letter) => String.fromCodePoint(127397 + letter.charCodeAt(0))).join("")
}

/** A country as an administrator reads it: its flag and its French name, whatever the list knows. */
export function countryLabel(code: string) {
  const upper = code.toUpperCase()
  const known = COUNTRIES.find((country) => country.code === upper)
  if (known) return { flag: known.flag, name: known.name }
  let name = upper
  try {
    name = names.of(upper) ?? upper
  } catch {
    // An unknown code stays as it is: better a code than nothing.
  }
  return { flag: /^[A-Z]{2}$/.test(upper) ? flagOf(upper) : "", name }
}

export const isAfrican = (code: string) => AFRICAN_COUNTRY_CODES.has(code.toUpperCase())

const REGIONS: [string, string[]][] = [
  ["Afrique centrale", ["CM", "CF", "TD", "CG", "CD", "GQ", "GA", "ST", "AO"]],
  ["Afrique de l'Ouest", ["BJ", "BF", "CV", "CI", "GM", "GH", "GN", "GW", "LR", "ML", "MR", "NE", "NG", "SN", "SL", "TG"]],
  ["Afrique du Nord", ["DZ", "EG", "LY", "MA", "TN"]],
  ["Afrique de l'Est", ["BI", "KM", "DJ", "ER", "ET", "KE", "MG", "MW", "MU", "MZ", "RW", "SC", "SO", "SS", "SD", "TZ", "UG", "ZM", "ZW"]],
  ["Afrique australe", ["ZA", "NA", "BW", "LS", "SZ"]],
  ["Europe", ["FR", "BE", "CH", "DE", "GB", "IT", "ES", "PT", "NL", "LU", "IE", "SE", "NO", "DK", "FI", "AT", "PL", "RO", "GR", "CZ", "HU", "BG", "UA", "RU", "MC", "IS", "HR", "RS", "SK", "SI", "LT", "LV", "EE"]],
  ["Amérique du Nord", ["US", "CA", "MX"]],
  ["Amérique latine et Caraïbes", ["BR", "AR", "CO", "CL", "PE", "VE", "UY", "PY", "BO", "EC", "HT", "DO", "CU", "JM", "GP", "MQ", "GF", "PA", "CR"]],
  ["Asie et Moyen-Orient", ["CN", "IN", "JP", "KR", "SG", "AE", "SA", "TR", "LB", "IL", "QA", "KW", "JO", "PK", "BD", "VN", "TH", "ID", "MY", "PH", "HK", "TW", "IR", "IQ", "OM"]],
  ["Océanie", ["AU", "NZ", "NC", "PF"]],
]

export const OTHER_REGION = "Autres pays"

const regionByCode = new Map(REGIONS.flatMap(([name, codes]) => codes.map((code) => [code, name] as const)))

/** The part of the world a country belongs to, as the audience page groups them. */
export const regionOf = (code: string) => regionByCode.get(code.toUpperCase()) ?? OTHER_REGION
