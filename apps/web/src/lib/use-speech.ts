"use client";

import { useCallback, useState } from "react";

export type SpeakOptions = {
  lang?: string;
  rate?: number;
};

function canUseSpeechSynthesis() {
  return (
    typeof window !== "undefined" &&
    "speechSynthesis" in window &&
    typeof window.SpeechSynthesisUtterance === "function"
  );
}

/**
 * Thin wrapper over the Web Speech API (SpeechSynthesis) for pronouncing
 * vocabulary words and example sentences. Degrades gracefully when the browser
 * does not support speech synthesis (`supported` is false and `speak` is a no-op).
 */
export function useSpeech() {
  const [supported] = useState(canUseSpeechSynthesis);
  const [speaking, setSpeaking] = useState(false);

  const speak = useCallback(
    (text: string, options: SpeakOptions = {}) => {
      if (!canUseSpeechSynthesis() || !text.trim()) {
        return;
      }

      const synth = window.speechSynthesis;
      synth.cancel();

      const utterance = new window.SpeechSynthesisUtterance(text);
      utterance.lang = options.lang ?? "en-US";
      utterance.rate = options.rate ?? 0.95;
      utterance.onstart = () => setSpeaking(true);
      utterance.onend = () => setSpeaking(false);
      utterance.onerror = () => setSpeaking(false);

      synth.speak(utterance);
    },
    [],
  );

  const stop = useCallback(() => {
    if (typeof window !== "undefined" && "speechSynthesis" in window) {
      window.speechSynthesis.cancel();
      setSpeaking(false);
    }
  }, []);

  return { supported, speaking, speak, stop };
}
