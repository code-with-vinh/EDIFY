"use client";

import { Button, Tooltip } from "antd";
import { Volume2 } from "lucide-react";
import type { MouseEvent } from "react";

import { useSpeech } from "@/lib/use-speech";

type Props = {
  text: string;
  lang?: string;
  size?: "small" | "middle" | "large";
  label?: string;
};

/**
 * Plays the pronunciation of a word or sentence via the Web Speech API.
 * Renders nothing when the browser has no speech synthesis support.
 */
export function PronounceButton({ text, lang = "en-US", size = "small", label = "Play pronunciation" }: Props) {
  const { supported, speaking, speak } = useSpeech();

  if (!supported || !text.trim()) {
    return null;
  }

  function handleClick(event: MouseEvent<HTMLElement>) {
    event.stopPropagation();
    speak(text, { lang });
  }

  return (
    <Tooltip title={label}>
      <Button
        aria-label={label}
        size={size}
        type="text"
        shape="circle"
        loading={speaking}
        icon={<Volume2 size={16} />}
        onClick={handleClick}
      />
    </Tooltip>
  );
}
