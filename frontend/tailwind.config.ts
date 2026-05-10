import type { Config } from "tailwindcss";

export default {
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        ink: "#172026",
        steel: "#56616a",
        moss: "#3f6f57",
        rust: "#a6532f",
        mist: "#eef3f1"
      }
    }
  },
  plugins: []
} satisfies Config;
