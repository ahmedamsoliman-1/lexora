import { z } from "zod";

import {
  ACCENTS,
  EDITOR_FONT_SIZE_MAX,
  EDITOR_FONT_SIZE_MIN,
  EDITOR_WIDTHS,
  LINE_HEIGHTS,
  THEMES,
} from "@/lib/preferences";

export const preferencesSchema = z.object({
  theme: z.enum(THEMES),
  accent: z.enum(ACCENTS),
  editorFontSize: z
    .number()
    .int()
    .min(EDITOR_FONT_SIZE_MIN)
    .max(EDITOR_FONT_SIZE_MAX),
  editorWidth: z.enum(EDITOR_WIDTHS),
  lineHeight: z.enum(LINE_HEIGHTS),
  reducedMotion: z.boolean(),
  autoCheckWriting: z.boolean(),
  writingLanguage: z.string().min(1).max(32),
  spellcheck: z.boolean(),
});

export const updatePreferencesSchema = preferencesSchema.partial();

export type PreferencesInput = z.infer<typeof preferencesSchema>;
export type UpdatePreferencesInput = z.infer<typeof updatePreferencesSchema>;
