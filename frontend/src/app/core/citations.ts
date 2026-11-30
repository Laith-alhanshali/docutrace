/** A piece of an answer: plain text, inline code, or a citation like "payment-runbook.md #1". */
export interface AnswerPart {
  text: string;
  label?: string;   // set only for citations
  code?: boolean;   // set only for `inline code`
}

// Matches "[name #number]" (group 1) or `code` (group 2)
const TOKEN = /\[([^\]\[]+? #\d+)\]|`([^`\n]+)`/g;

/** Splits an answer into text, code and citation parts, in order. */
export function splitCitations(answer: string): AnswerPart[] {
  const parts: AnswerPart[] = [];
  let last = 0;
  for (const match of answer.matchAll(TOKEN)) {
    if (match.index > last) {
      parts.push({ text: answer.slice(last, match.index) });
    }
    if (match[1]) {
      parts.push({ text: match[0], label: match[1] });
    } else {
      parts.push({ text: match[2], code: true });
    }
    last = match.index + match[0].length;
  }
  if (last < answer.length) {
    parts.push({ text: answer.slice(last) });
  }
  return parts;
}

/** The label used everywhere for a chunk, the same format the model cites. */
export function chunkLabel(sourceDoc: string, chunkIndex: number): string {
  return `${sourceDoc} #${chunkIndex}`;
}
