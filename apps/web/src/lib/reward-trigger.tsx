"use client";

import React from "react";
import { Modal } from "antd";
import { Sparkles } from "lucide-react";
import confetti from "canvas-confetti";
import { BanhMiIcon } from "@/components/brand/BanhMiIcon";

/**
 * Fires high-performance confetti particles from the bottom-left and bottom-right 
 * corners of the screen (absolute bottom: y = 1.0), angled towards the center.
 */
export function triggerConfetti() {
  const defaults = {
    spread: 75,
    ticks: 150,
    gravity: 0.9,
    decay: 0.93,
    scalar: 1.2,
    zIndex: 20000, // Ensure it's on top of all modal layers
    startVelocity: 55,
  };

  // --- Wave 1: Strong initial burst from the bottom corners ---
  // Bottom-left corner, angled up-right (45 degrees)
  void confetti({
    ...defaults,
    particleCount: 70,
    angle: 45,
    origin: { x: 0, y: 1 },
  });

  // Bottom-right corner, angled up-left (135 degrees)
  void confetti({
    ...defaults,
    particleCount: 70,
    angle: 135,
    origin: { x: 1, y: 1 },
  });

  // --- Wave 2: Wider, slightly softer burst (after 180ms) ---
  setTimeout(() => {
    void confetti({
      ...defaults,
      spread: 95,
      particleCount: 50,
      angle: 55,
      startVelocity: 45,
      origin: { x: 0, y: 1 },
    });

    void confetti({
      ...defaults,
      spread: 95,
      particleCount: 50,
      angle: 125,
      startVelocity: 45,
      origin: { x: 1, y: 1 },
    });
  }, 180);

  // --- Wave 3: Final light flutter (after 350ms) ---
  setTimeout(() => {
    void confetti({
      ...defaults,
      spread: 60,
      particleCount: 30,
      angle: 65,
      startVelocity: 35,
      origin: { x: 0, y: 1 },
    });

    void confetti({
      ...defaults,
      spread: 60,
      particleCount: 30,
      angle: 115,
      startVelocity: 35,
      origin: { x: 1, y: 1 },
    });
  }, 350);
}

/**
 * Displays a premium, centered celebratory modal listing XP and Bánh Mì rewards.
 * Uses the clapping dragon mascot and inherits the application's font family.
 */
export function showRewardPopup(xp: number, nonLa: number) {
  // Only execute on the client side
  if (typeof window === "undefined") return;

  // Trigger the multi-wave confetti
  triggerConfetti();

  // If there are no positive rewards, don't show the popup
  if (xp <= 0 && nonLa <= 0) return;

  Modal.info({
    icon: null, // Custom layout handles the decoration
    centered: true,
    width: 380,
    okText: "Tiếp tục",
    maskClosable: true,
    content: (
      <div style={{ 
        textAlign: "center", 
        padding: "16px 0 8px",
        fontFamily: "var(--font-main), sans-serif" 
      }}>
        {/* Dynamic bouncing animation definition */}
        <style>{`
          @keyframes mascotBounce {
            0%, 100% { transform: translateY(0) scale(1); }
            50% { transform: translateY(-8px) scale(1.02); }
          }
        `}</style>

        {/* Clapping Dragon Mascot */}
        <div style={{ display: "flex", justifyContent: "center", marginBottom: "16px" }}>
          <img 
            src="/mascot/clap_hand.png" 
            alt="Clapping Dragon Mascot" 
            style={{ 
              width: "140px", 
              height: "auto", 
              animation: "mascotBounce 1.8s infinite ease-in-out" 
            }} 
          />
        </div>

        {/* Modal Title */}
        <h3 style={{ 
          fontWeight: 800, 
          fontSize: "22px", 
          color: "#0f172a", 
          margin: "0 0 10px",
          fontFamily: "var(--font-title), var(--font-main), sans-serif"
        }}>
          Hoàn thành xuất sắc!
        </h3>

        {/* Description */}
        <p style={{ 
          fontSize: "14px", 
          color: "#475569", 
          margin: "0 0 24px",
          lineHeight: "1.5",
          fontFamily: "var(--font-main), sans-serif"
        }}>
          Bạn đã xuất sắc vượt qua phần học này và nhận được:
        </p>
        
        {/* Reward Badges */}
        <div style={{ 
          display: "flex", 
          justifyContent: "center", 
          gap: "16px", 
          marginBottom: "12px",
          fontFamily: "var(--font-main), sans-serif"
        }}>
          {xp > 0 && (
            <div style={{
              display: "inline-flex",
              alignItems: "center",
              gap: "8px",
              background: "#fef3c7",
              color: "#d97706",
              padding: "8px 16px",
              borderRadius: "24px",
              fontWeight: 700,
              fontSize: "15px",
              border: "1px solid #fde68a",
              boxShadow: "0 2px 4px rgba(217, 119, 6, 0.05)"
            }}>
              <Sparkles size={18} />
              +{xp} XP
            </div>
          )}
          {nonLa > 0 && (
            <div style={{
              display: "inline-flex",
              alignItems: "center",
              gap: "8px",
              background: "#ffedd5",
              color: "#ea580c",
              padding: "8px 16px",
              borderRadius: "24px",
              fontWeight: 700,
              fontSize: "15px",
              border: "1px solid #fed7aa",
              boxShadow: "0 2px 4px rgba(234, 88, 12, 0.05)"
            }}>
              <BanhMiIcon size={20} />
              +{nonLa} Bánh Mì
            </div>
          )}
        </div>
      </div>
    ),
    okButtonProps: {
      style: {
        background: "linear-gradient(135deg, #f59e0b 0%, #ea580c 100%)",
        border: "none",
        borderRadius: "8px",
        height: "42px",
        fontWeight: 700,
        fontSize: "15px",
        fontFamily: "var(--font-main), sans-serif",
        width: "100%",
        marginTop: "16px",
        boxShadow: "0 4px 10px rgba(234, 88, 12, 0.2)",
        cursor: "pointer"
      }
    }
  });
}


