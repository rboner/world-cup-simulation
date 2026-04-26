// frontend/src/data/marqueePlayers.ts

export type MarqueePlayer = {
  /** Substring matched (case-insensitive) against player.name to find this marquee in the squad. */
  nameMatch: string
  /** Stable image URL — Wikimedia Commons preferred. */
  photoUrl: string
}

/**
 * Curated marquee per WC2026 qualifying team. Keyed by team.code (e.g. "USA").
 *
 * Selection logic (in TeamProfile.tsx):
 *   1. Look up MARQUEE_PLAYERS[team.code]
 *   2. Find player whose name includes nameMatch (case-insensitive)
 *   3. If matched → use that player + photoUrl (with onError → initials fallback)
 *   4. Else → highest-overall computed marquee + initials avatar
 *
 * Note on V5-renamed teams: RSA, CPV, HAI, CUW, BIH, SWE, CZE, JOR, COD all
 * inherit the original Kaggle squad of the team they replaced (see V5 migration
 * comment), so the marquee here is picked from the *actual seeded squad*, not
 * the country whose flag the team now flies. This is cosmetically imperfect
 * (e.g. JOR's marquee is Vlahović, who is Serbian) but it's the only way every
 * entry can resolve against a real squad row.
 *
 * Updating: visit https://en.wikipedia.org/wiki/<player_name>, right-click the
 * lead photo → "Copy image address". The upload.wikimedia.org URL is what to
 * paste into photoUrl. If a URL ever rots, the <img onError> handler shows
 * initials, so the page never breaks.
 */
export const MARQUEE_PLAYERS: Record<string, MarqueePlayer> = {
  // CONCACAF
  CAN: {
    nameMatch: 'Davies',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/f/ff/Alphonso_Davies_in_2022.jpg',
  },
  CUW: {
    nameMatch: 'Navas',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/d/dc/Keylor_Navas_2018_%28cropped%29.jpg',
  },
  HAI: {
    nameMatch: 'Bailey',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/f/f7/Leon_Bailey_bei_der_Saisoneroeffnung_August_2018.jpg',
  },
  MEX: {
    nameMatch: 'Lozano',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/e/e3/Hirving_Lozano.png',
  },
  PAN: {
    nameMatch: 'Carrasquilla',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/d/dc/Inter_Miami_CF_3-1_UNAM_%286_August_2025%29_27_%28cropped%29.jpg',
  },
  USA: {
    nameMatch: 'Pulisic',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/7/71/Christian_Pulisic_USMNT_v_Belgium_Mar_28_2026-73_%28cropped%29.jpg',
  },

  // CONMEBOL
  ARG: {
    nameMatch: 'Messi',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/6/6b/Lionel_Messi_White_House_2026_%283x4_cropped%29.jpg',
  },
  BRA: {
    nameMatch: 'Vini',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/c/c6/2023_05_06_Final_de_la_Copa_del_Rey_-_52879242230_%28cropped%29.jpg',
  },
  COL: {
    nameMatch: 'Díaz',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/c/c7/FC_RB_Salzburg_gegen_FC_Bayern_M%C3%BCnchen_%282026-01-06_Testspiel%29_40_%28Luiz_D%C3%ADaz%29.jpg',
  },
  ECU: {
    nameMatch: 'Caicedo',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/2/28/Moises_Caicedo_2022_%28cropped%29.jpg',
  },
  PAR: {
    nameMatch: 'Almir',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/1/19/Miguel_Almir%C3%B3n_Red_Bull_Atlanta_5.31.25-069_%28cropped%29.jpg',
  },
  URU: {
    nameMatch: 'Valverde',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/7/73/Federico_Valverde_2021_%28cropped%29.jpg',
  },

  // UEFA
  AUT: {
    nameMatch: 'Alaba',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/3/3f/David_Alaba_Training_2019-04-10_FC_Bayern_Muenchen-4_%28cropped%29.jpg',
  },
  BEL: {
    nameMatch: 'De Bruyne',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/4/40/Kevin_De_Bruyne_USMNT_v_Belgium_Mar_28_2026-64_%28cropped%29.jpg',
  },
  BIH: {
    nameMatch: 'Donnarumma',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/2/2d/Norway_Italy_-_June_2025_A_17_%28Gianluigi_Donnarumma%29.jpg',
  },
  CRO: {
    nameMatch: 'Modri',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/1/1b/Ofrenda_de_la_Liga_y_la_Champions-57-L.Mill%C3%A1n_%2852109310843%29_%28Luka_Modri%C4%87%29.jpg',
  },
  CZE: {
    nameMatch: 'Lewandowski',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/2/26/2019147183134_2019-05-27_Fussball_1.FC_Kaiserslautern_vs_FC_Bayern_M%C3%BCnchen_-_Sven_-_1D_X_MK_II_-_0228_-_B70I8527_%28cropped%29.jpg',
  },
  ENG: {
    nameMatch: 'Bellingham',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/f/f9/25th_Laureus_World_Sports_Awards_-_Red_Carpet_-_Jude_Bellingham_-_240422_190551-2_%28cropped%29.jpg',
  },
  ESP: {
    nameMatch: 'Pedri',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/1/13/Pedri.jpg',
  },
  FRA: {
    nameMatch: 'Mbapp',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/6/66/Picture_with_Mbapp%C3%A9_%28cropped_and_rotated%29.jpg',
  },
  GER: {
    nameMatch: 'Musiala',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/4/44/Jamal_Musiala_2022_%28cropped%29.jpg',
  },
  NED: {
    nameMatch: 'van Dijk',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/5/5d/20160604_AUT_NED_8876_%28cropped%29.jpg',
  },
  NOR: {
    nameMatch: 'Haaland',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/7/71/Erling_Haaland_June_2025.jpg',
  },
  POR: {
    nameMatch: 'Bernardo',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/c/cf/Bernardo_Silva_%28Isto_%C3%89_Gozar_Com_Quem_Trabalha%2C_2024%29.png',
  },
  SCO: {
    nameMatch: 'Robertson',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/4/40/First_Minister_meets_with_Scottish_National_Football_Team_%28cropped_2%29.jpg',
  },
  SUI: {
    nameMatch: 'Xhaka',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/0/01/Granit_Xhaka_%28cropped%29.jpg',
  },
  SWE: {
    nameMatch: 'Christensen',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/6/6d/Andreas_Christensen_2019.jpg',
  },
  TUR: {
    nameMatch: 'alhano',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/d/d7/AUT_vs._TUR_2016-03-29_%28342%29.jpg',
  },

  // AFC
  AUS: {
    nameMatch: 'Irvine',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/6/66/4822293_AE7I6590_%28Jackson_Irvine%29.jpg',
  },
  IRN: {
    nameMatch: 'Taremi',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/7/74/Iran_-_Japan%2C_AFC_Asian_Cup_2019_42_%28cropped%29.jpg',
  },
  IRQ: {
    nameMatch: 'Hussein',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/7/78/4822953_AE7I9053_%28cropped2%29.jpg',
  },
  JOR: {
    nameMatch: 'Vlahovi',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/d/d9/Incontro_con_le_squadre_finaliste_della_Coppa_Italia_di_calcio_Frecciarossa_Atalanta_-_Juventus_05_%28Du%C5%A1an_Vlahovi%C4%87%29.jpg',
  },
  JPN: {
    nameMatch: 'Kubo',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/b/be/Takefusa_Kubo_2019.png',
  },
  KOR: {
    nameMatch: 'Heung Min',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/b/b0/BFA_2023_-2_Heung-Min_Son_%28cropped%29.jpg',
  },
  KSA: {
    nameMatch: 'Al Dawsari',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/6/6d/Salem_Al-Dawsari_2018.jpg',
  },
  QAT: {
    nameMatch: 'Afif',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/c/c5/Qatar_v_Lebanon_%2837%29_%28cropped%29.jpg',
  },
  UZB: {
    nameMatch: 'Shomurodov',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/thumb/1/15/Eldor_Shomurodov_14_%C4%B0stanbul_Ba%C5%9Fak%C5%9Fehir_FK_20250731_%2810%29_%28cropped%29.jpg/3840px-Eldor_Shomurodov_14_%C4%B0stanbul_Ba%C5%9Fak%C5%9Fehir_FK_20250731_%2810%29_%28cropped%29.jpg',
  },

  // CAF
  ALG: {
    nameMatch: 'Mahrez',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/4/45/Mahrez_2021.jpg',
  },
  CIV: {
    nameMatch: 'Haller',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/3/39/S%C3%A9bastien_Haller_2.jpg',
  },
  COD: {
    nameMatch: 'Szoboszlai',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/5/52/Dominik_Szoboszlai_04012026_%281%29.jpg',
  },
  CPV: {
    nameMatch: 'Onana',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/6/67/Andr%C3%A9_Onana.jpg',
  },
  EGY: {
    nameMatch: 'Salah',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/4/4a/Mohamed_Salah_2018.jpg',
  },
  GHA: {
    nameMatch: 'Kudus',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/e/ef/Mohammed_Kudus_of_West_Ham_United.jpeg',
  },
  MAR: {
    nameMatch: 'Hakimi',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/f/f1/Achraf_Hakimi_vs_Niger%2C_5_Sept_2025.jpg',
  },
  RSA: {
    nameMatch: 'Osimhen',
    photoUrl: 'https://upload.wikimedia.org/wikipedia/commons/3/34/Victor-osimhen-nigeria-2024-3-4.jpg',
  },
  SEN: {
    nameMatch: 'Mané',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/f/f5/Esteghlal_F.C._v_Al_Nassr_FC%2C_3_March_2025%2C_Sadio_Man%C3%A9.jpg',
  },
  TUN: {
    nameMatch: 'Skhiri',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/b/bf/2021-08-08_FC_Carl_Zeiss_Jena_gegen_1._FC_K%C3%B6ln_%28DFB-Pokal%29_by_Sandro_Halank%E2%80%93182_%28cropped2%29.jpg',
  },

  // OFC
  NZL: {
    nameMatch: 'Wood',
    photoUrl:
      'https://upload.wikimedia.org/wikipedia/commons/6/67/Chris_Wood_%28cropped%29.jpg',
  },
}
