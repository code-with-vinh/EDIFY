"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  Alert,
  Button,
  Card,
  ConfigProvider,
  InputNumber,
  Progress,
  Space,
  Typography,
} from "antd";
import { ArrowLeft, ArrowRight, CheckCircle2, Sparkles } from "lucide-react";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { LoadingState } from "@/components/feedback/LoadingState";
import { MascotCoach } from "@/components/mascot/MascotCoach";
import { getStoredToken } from "@/lib/auth";
import { edifyTheme } from "@/lib/brand-theme";
import {
  getPreferences,
  saveOnboardingPreferences,
  type DailyTargetType,
  type LearnerLevel,
  type LearnerPreferenceInput,
  type LearningGoal,
} from "@/lib/personalization-api";

type SurveyDraft = {
  level: LearnerLevel | null;
  focusAreas: LearningGoal[];
  dailyTargetType: DailyTargetType | null;
  dailyTargetValue: number | null;
};

type Question =
  | {
      key: "level";
      title: string;
      subtitle: string;
      type: "select";
      options: { value: LearnerLevel; label: string; description: string }[];
    }
  | {
      key: "goal";
      title: string;
      subtitle: string;
      type: "multi-select";
      options: { value: LearningGoal; label: string; description: string }[];
    }
  | {
      key: "dailyTargetType";
      title: string;
      subtitle: string;
      type: "select";
      options: { value: DailyTargetType; label: string; description: string }[];
    }
  | {
      key: "dailyTargetValue";
      title: string;
      subtitle: string;
      type: "number";
      min: number;
      max: number;
      placeholder: string;
    }
  ;

const questions: Question[] = [
  {
    key: "goal",
    title: "What are you focusing on?",
    subtitle: "Choose every area you want EDIFY to prioritize.",
    type: "multi-select",
    options: [
      { value: "COMMUNICATION", label: "Communication", description: "Speaking and everyday English" },
      { value: "EXAM_PREPARATION", label: "Exam preparation", description: "TOEIC, IELTS, or school exams" },
      { value: "VOCABULARY_IMPROVEMENT", label: "Vocabulary", description: "Build a stronger word base" },
      { value: "GRAMMAR_IMPROVEMENT", label: "Grammar", description: "Sharpen sentence structure" },
      { value: "LISTENING_IMPROVEMENT", label: "Listening", description: "Train your ear with native speech" },
      { value: "READING_IMPROVEMENT", label: "Reading", description: "Read articles and passages with confidence" },
      { value: "SPEAKING_SHADOWING", label: "Speaking / Shadowing", description: "Practice pronunciation and speaking rhythm" },
    ],
  },
  {
    key: "dailyTargetType",
    title: "How do you want to measure your daily target?",
    subtitle: "Choose the metric that motivates you most.",
    type: "select",
    options: [
      { value: "MINUTES", label: "Minutes per day", description: "Track time spent learning" },
      { value: "WORDS", label: "Words per day", description: "Track new vocabulary you study" },
      { value: "QUIZZES", label: "Quizzes per day", description: "Track quiz attempts you finish" },
    ],
  },
  {
    key: "dailyTargetValue",
    title: "How much do you want to do each day?",
    subtitle: "You can adjust this later from your profile.",
    type: "number",
    min: 1,
    max: 240,
    placeholder: "15",
  },
];

const focusAreaOrder: LearningGoal[] = [
  "COMMUNICATION",
  "EXAM_PREPARATION",
  "VOCABULARY_IMPROVEMENT",
  "GRAMMAR_IMPROVEMENT",
  "LISTENING_IMPROVEMENT",
  "READING_IMPROVEMENT",
  "SPEAKING_SHADOWING",
];

function defaultDailyTarget(type: DailyTargetType | null): number {
  switch (type) {
    case "MINUTES":
      return 15;
    case "WORDS":
      return 10;
    case "QUIZZES":
      return 2;
    default:
      return 15;
  }
}

export default function OnboardingPage() {
  const router = useRouter();
  const [draft, setDraft] = useState<SurveyDraft>({
    level: "A2",
    focusAreas: [],
    dailyTargetType: null,
    dailyTargetValue: null,
  });
  const [step, setStep] = useState(0);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    getPreferences(token)
      .then((existing) => {
        // If the user already has saved preferences, prefill but still let them
        // walk through the survey one more time.
        setDraft({
          level: existing.level ?? "A2",
          focusAreas: existing.focusAreas?.length ? existing.focusAreas : existing.goal ? [existing.goal] : [],
          dailyTargetType: existing.dailyTargetType ?? null,
          dailyTargetValue: existing.dailyTargetValue ?? null,
        });
      })
      .catch(() => undefined)
      .finally(() => setLoading(false));
  }, [router]);

  const total = questions.length;
  const current = questions[step];
  const percent = useMemo(() => Math.round(((step + 1) / total) * 100), [step, total]);
  const onboardingCoachMessage =
    step === total - 1
      ? "Last step. Pick a target that feels easy to repeat, then I will help you keep the streak alive."
      : step === 0
        ? "Choose what you want to improve first. Your short opening mission will find the right level."
        : "Good choice. Each answer helps me suggest a cleaner daily learning path.";

  function update<TKey extends keyof SurveyDraft>(key: TKey, value: SurveyDraft[TKey]) {
    setDraft((existing) => ({ ...existing, [key]: value }));
  }

  function isCurrentValid(): boolean {
    switch (current.key) {
      case "level":
        return draft.level !== null;
      case "goal":
        return draft.focusAreas.length > 0;
      case "dailyTargetType":
        return draft.dailyTargetType !== null;
      case "dailyTargetValue":
        return draft.dailyTargetValue !== null && draft.dailyTargetValue > 0;
      default:
        return false;
    }
  }

  async function next() {
    if (!isCurrentValid()) {
      return;
    }
    if (step < total - 1) {
      setStep(step + 1);
      return;
    }

    const token = getStoredToken();
    if (!token) {
      router.replace("/login");
      return;
    }
    if (
      !draft.level ||
      draft.focusAreas.length === 0 ||
      !draft.dailyTargetType ||
      !draft.dailyTargetValue
    ) {
      setError("Please answer every question before finishing.");
      return;
    }
    const sortedFocusAreas = sortFocusAreas(draft.focusAreas);
    const payload: LearnerPreferenceInput = {
      level: draft.level,
      goal: sortedFocusAreas[0],
      focusAreas: sortedFocusAreas,
      dailyTargetType: draft.dailyTargetType,
      dailyTargetValue: draft.dailyTargetValue,
    };
    setSubmitting(true);
    try {
      await saveOnboardingPreferences(token, payload);
      router.replace("/onboarding/placement");
    } catch {
      setError("Could not save your answers. Please try again.");
    } finally {
      setSubmitting(false);
    }
  }

  function previous() {
    if (step > 0) {
      setStep(step - 1);
    }
  }

  if (loading) {
    return (
      <ConfigProvider theme={edifyTheme}>
        <main className="edify-auth-page">
          <Card className="edify-auth-card">
            <LoadingState label="Preparing onboarding" />
          </Card>
        </main>
      </ConfigProvider>
    );
  }

  return (
    <ConfigProvider theme={edifyTheme}>
      <main className="edify-auth-page">
        <Card className="edify-auth-card edify-onboarding-card">
          <div className="edify-onboarding-header">
            <Link href="/" className="edify-auth-brand">
              <BrandLogo />
              <Typography.Text strong>EDIFY</Typography.Text>
            </Link>
            <Space size={8} align="center">
              <Sparkles size={16} />
              <Typography.Text type="secondary">
                Step {step + 1} of {total}
              </Typography.Text>
            </Space>
          </div>

          <Progress
            percent={percent}
            showInfo={false}
            strokeColor="#788417"
            railColor="#ebe6d6"
            style={{ marginBottom: 16 }}
          />

          <MascotCoach
            className="edify-onboarding-mascot"
            imageSize={64}
            message={onboardingCoachMessage}
            tone={step === total - 1 ? "celebration" : "coach"}
            variant="compact"
          />

          <Typography.Title level={2} style={{ marginBottom: 6 }}>
            {current.title}
          </Typography.Title>
          <Typography.Paragraph type="secondary" style={{ marginBottom: 18 }}>
            {current.subtitle}
          </Typography.Paragraph>

          {error ? <Alert className="mb-4" type="error" showIcon title={error} /> : null}

          <div className="edify-onboarding-body">
            {current.type === "select" && current.key === "level" ? (
              <div className="edify-onboarding-options">
                {current.options.map((option) => {
                  const isActive = draft.level === option.value;
                  return (
                    <button
                      key={option.value}
                      type="button"
                      className={`edify-onboarding-option${isActive ? " is-active" : ""}`}
                      onClick={() => update("level", option.value)}
                    >
                      <span className="edify-onboarding-option-label">{option.label}</span>
                      <span className="edify-onboarding-option-desc">{option.description}</span>
                      {isActive ? <CheckCircle2 size={18} aria-hidden /> : null}
                    </button>
                  );
                })}
              </div>
            ) : null}

            {current.type === "multi-select" && current.key === "goal" ? (
              <div className="edify-onboarding-options">
                {current.options.map((option) => {
                  const isActive = draft.focusAreas.includes(option.value);
                  return (
                    <button
                      key={option.value}
                      type="button"
                      className={`edify-onboarding-option${isActive ? " is-active" : ""}`}
                      onClick={() =>
                        update(
                          "focusAreas",
                          isActive
                            ? sortFocusAreas(draft.focusAreas.filter((value) => value !== option.value))
                            : sortFocusAreas([...draft.focusAreas, option.value]),
                        )
                      }
                    >
                      <span className="edify-onboarding-option-label">{option.label}</span>
                      <span className="edify-onboarding-option-desc">{option.description}</span>
                      {isActive ? <CheckCircle2 size={18} aria-hidden /> : null}
                    </button>
                  );
                })}
              </div>
            ) : null}

            {current.type === "select" && current.key === "dailyTargetType" ? (
              <div className="edify-onboarding-options">
                {current.options.map((option) => {
                  const isActive = draft.dailyTargetType === option.value;
                  return (
                    <button
                      key={option.value}
                      type="button"
                      className={`edify-onboarding-option${isActive ? " is-active" : ""}`}
                      onClick={() => {
                        update("dailyTargetType", option.value);
                        if (draft.dailyTargetValue === null) {
                          update("dailyTargetValue", defaultDailyTarget(option.value));
                        }
                      }}
                    >
                      <span className="edify-onboarding-option-label">{option.label}</span>
                      <span className="edify-onboarding-option-desc">{option.description}</span>
                      {isActive ? <CheckCircle2 size={18} aria-hidden /> : null}
                    </button>
                  );
                })}
              </div>
            ) : null}

            {current.type === "number" ? (
              <div className="edify-onboarding-input-row">
                <InputNumber
                  min={current.min}
                  max={current.max}
                  value={draft.dailyTargetValue ?? undefined}
                  onChange={(value) =>
                    update("dailyTargetValue", typeof value === "number" ? value : null)
                  }
                  placeholder={current.placeholder}
                  style={{ width: "100%" }}
                />
                <Typography.Text type="secondary">
                  Picked target type: {draft.dailyTargetType ?? "not set"}
                </Typography.Text>
              </div>
            ) : null}

          </div>

          <Space wrap style={{ justifyContent: "space-between", width: "100%", marginTop: 24 }}>
            <Button
              icon={<ArrowLeft size={16} />}
              disabled={step === 0 || submitting}
              onClick={previous}
            >
              Back
            </Button>
            <Button
              type="primary"
              icon={step === total - 1 ? <CheckCircle2 size={16} /> : <ArrowRight size={16} />}
              loading={submitting}
              disabled={!isCurrentValid()}
              onClick={next}
            >
              {step === total - 1 ? "Finish" : "Next"}
            </Button>
          </Space>
        </Card>
      </main>
    </ConfigProvider>
  );
}

function sortFocusAreas(values: LearningGoal[]) {
  return [...values].sort((left, right) => focusAreaOrder.indexOf(left) - focusAreaOrder.indexOf(right));
}
