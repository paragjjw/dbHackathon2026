/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./src/**/*.{html,ts}"],
  theme: {
    extend: {
      colors: {
        // Structural colors are backed by CSS custom properties (see styles.scss) so a single
        // `data-theme="light"` / `"dark"` attribute swap re-themes every usage across the app —
        // no per-component edits needed. Brand red stays fixed in both themes.
        white: "rgb(var(--c-white) / <alpha-value>)",
        black: "rgb(var(--c-black) / <alpha-value>)",
        slate: {
          200: "rgb(var(--c-slate-200) / <alpha-value>)",
          300: "rgb(var(--c-slate-300) / <alpha-value>)",
          400: "rgb(var(--c-slate-400) / <alpha-value>)",
          500: "rgb(var(--c-slate-500) / <alpha-value>)",
        },
        db: {
          // Deutsche Bank blue accent (kept under the `red` keys so every existing
          // `db-red` usage across the app re-themes to DB blue with zero churn).
          red: "#1e6ef2",
          redDark: "#1552c9",
          blue: "#1e6ef2",
          blueDark: "#1552c9",
          navy: "#0a1a33",
          ink: "rgb(var(--c-ink) / <alpha-value>)",
          panel: "rgb(var(--c-panel) / <alpha-value>)",
          panel2: "rgb(var(--c-panel2) / <alpha-value>)",
          line: "rgb(var(--c-line) / <alpha-value>)",
        },
        risk: {
          low: "#22c55e",
          medium: "#eab308",
          high: "#f97316",
          critical: "#ef4444",
        },
      },

      fontFamily: {
        sans: ["Inter", "system-ui", "sans-serif"],
      },

      boxShadow: {
        glow: "0 0 0 1px rgba(30,110,242,.30), 0 8px 30px rgba(3,10,26,.55)",
      },

      keyframes: {
        pop: {
          "0%": { transform: "scale(.96)", opacity: "0" },
          "100%": { transform: "scale(1)", opacity: "1" },
        },
        slideIn: {
          "0%": { transform: "translateX(24px)", opacity: "0" },
          "100%": { transform: "translateX(0)", opacity: "1" },
        },
      },

      animation: {
        pop: "pop .25s ease-out",
        slideIn: "slideIn .3s ease-out",
      },
    },
  },
  plugins: [],
};
