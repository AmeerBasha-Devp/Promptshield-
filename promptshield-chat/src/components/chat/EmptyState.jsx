import { useAuth } from "../../context/AuthContext";
import { ShieldIcon } from "../common/Icons";

const SUGGESTIONS = [
  "Draft a polite follow-up email to john.smith@acme.com about invoice 4471.",
  "Summarize this customer note: my name is Priya Sharma, call me on +91 98765 43210.",
  "Write a JavaScript function that masks email addresses.",
  "Explain how tokenization protects credit card data.",
];

export default function EmptyState({ onPick }) {
  const { user } = useAuth();
  const first = user?.name?.split(" ")[0];

  return (
    <div className="empty">
      <div className="empty__icon" aria-hidden="true">
        <ShieldIcon size={30} />
      </div>
      <h2 className="empty__title">{first ? `Hi ${first}, what can I help with?` : "What can I help with?"}</h2>
      <p className="empty__sub">
        Ask anything. PromptShield finds and masks personal data in your prompt before it reaches the AI.
      </p>
      <ul className="empty__chips">
        {SUGGESTIONS.map((s) => (
          <li key={s}>
            <button type="button" className="chip" onClick={() => onPick(s)}>
              {s}
            </button>
          </li>
        ))}
      </ul>
    </div>
  );
}
