import { useChat } from "../../context/ChatContext";

/** Shows and changes the AI model. Requests go to Spring Boot, which routes to the provider. */
export default function ModelSelect() {
  const { models, selectedModelId, selectedModel, selectModel, isSending } = useChat();

  return (
    <div className="model-select">
      <label htmlFor="model-select" className="model-select__label">
        Model
      </label>
      <div className="select-wrap">
        <select
          id="model-select"
          value={selectedModelId || ""}
          onChange={(e) => selectModel(e.target.value)}
          disabled={models.length === 0 || isSending}
          title={selectedModel?.description || ""}
        >
          {models.length === 0 && <option value="">Loading…</option>}
          {models.map((m) => (
            <option key={m.id} value={m.id}>
              {m.name} · {m.provider}
            </option>
          ))}
        </select>
      </div>
    </div>
  );
}
