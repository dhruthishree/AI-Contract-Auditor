from flask import Flask, request, jsonify
from flask_cors import CORS
from transformers import pipeline
import re
import nltk
from nltk.tokenize import sent_tokenize
import logging

# Download NLTK data (first run only)
try:
    nltk.data.find('tokenizers/punkt')
except LookupError:
    nltk.download('punkt')

app = Flask(__name__)
CORS(app)  # allow Java client to call

# Load sentiment model (DistilBERT)
sentiment_pipeline = pipeline("sentiment-analysis", model="distilbert-base-uncased-finetuned-sst-2-english")

# Legal weighting tuned for contract review
CRITICAL_KEYWORDS = {
    "unlimited liability": 0.95,
    "indemnify": 0.92,
    "indemnification": 0.92,
    "waiver of liability": 0.9,
    "liquidated damages": 0.88,
    "non-refundable": 0.86,
    "penalty": 0.84,
    "terminate this agreement at any time": 0.82,
    "without prior notice": 0.8,
    "without notice": 0.8,
    "access user property": 0.82,
    "without prior consent": 0.8,
    "not responsible for any damages": 0.82,
    "not responsible for damages": 0.8,
    "exclusive": 0.76,
    "non-compete": 0.8
}

ELEVATED_KEYWORDS = {
    "liability": 0.7,
    "limitation of liability": 0.72,
    "termination": 0.68,
    "breach": 0.68,
    "assignment": 0.62,
    "confidentiality": 0.58,
    "irrevocable": 0.68,
    "discretion of the company": 0.72,
    "changed at any time": 0.66,
    "damages": 0.65,
    "enter without permission": 0.74
}

MODERATE_KEYWORDS = {
    "notice": 0.42,
    "governing law": 0.46,
    "dispute resolution": 0.52,
    "arbitration": 0.54,
    "force majeure": 0.44,
    "warranty": 0.48,
    "representation": 0.44,
    "amendment": 0.42,
    "severability": 0.38,
    "audit rights": 0.5,
    "service levels": 0.46,
    "renewal": 0.48,
    "data retention": 0.54,
    "subprocessor": 0.52
}

MITIGATING_KEYWORDS = {
    "with thirty days written notice": 0.22,
    "with 30 days written notice": 0.22,
    "reasonable notice": 0.18,
    "written notice": 0.12,
    "cure period": 0.16,
    "may be terminated by either party": 0.22,
    "either party may terminate": 0.22,
    "material breach": 0.16,
    "limited to the fees paid": 0.26,
    "limited to fees paid": 0.26,
    "capped at the fees paid": 0.28,
    "total liability is capped": 0.24,
    "service credits": 0.22,
    "commercially reasonable efforts": 0.2,
    "during business hours": 0.1,
    "must be agreed in writing": 0.12,
    "mutual": 0.14,
    "both parties": 0.14,
    "once per year": 0.08,
    "sixty days notice": 0.16,
    "60 days notice": 0.16,
    "except for confidentiality breaches": 0.1,
    "routine service interruptions": 0.16,
    "payments are refundable": 0.28,
    "refundable within": 0.24,
    "responsible for any damages caused": 0.34,
    "responsible for damages caused": 0.34,
    "strict confidentiality and consent": 0.34,
    "handled with strict confidentiality": 0.3,
    "limited to the total amount paid": 0.34,
    "limited to the amount paid": 0.3,
    "due to negligence": 0.18
}

def clean_text(text):
    """Remove extra whitespace, control characters, and normalize."""
    text = re.sub(r'\s+', ' ', text)
    text = re.sub(r'[^\x00-\x7F]+', ' ', text)  # remove non-ASCII
    return text.strip()

def max_keyword_weight(sentence_lower, mapping):
    matches = [weight for phrase, weight in mapping.items() if phrase in sentence_lower]
    return max(matches) if matches else None

def mitigation_credit(sentence_lower):
    matches = [weight for phrase, weight in MITIGATING_KEYWORDS.items() if phrase in sentence_lower]
    return sum(matches)

def classify_risk(sentence, sentiment_score):
    """Blend legal keyword severity with the model signal."""
    sentence_lower = sentence.lower()
    mitigation = mitigation_credit(sentence_lower)

    critical_weight = max_keyword_weight(sentence_lower, CRITICAL_KEYWORDS)
    if critical_weight is not None:
        score = max(sentiment_score, critical_weight) - min(mitigation, 0.12)
        score = max(0.55, score)
        return ("HIGH", score) if score >= 0.74 else ("MEDIUM", score)

    elevated_weight = max_keyword_weight(sentence_lower, ELEVATED_KEYWORDS)
    if elevated_weight is not None:
        score = max(sentiment_score, elevated_weight) - min(mitigation, 0.2)
        score = max(0.18, score)
        if score < 0.38:
            return "LOW", score
        return ("HIGH", score) if score >= 0.75 else ("MEDIUM", score)

    moderate_weight = max_keyword_weight(sentence_lower, MODERATE_KEYWORDS)
    if moderate_weight is not None:
        score = max(sentiment_score, moderate_weight) - min(mitigation, 0.24)
        score = max(0.08, score)
        return ("MEDIUM", score) if score >= 0.46 else ("LOW", score)

    if sentiment_score >= 0.72:
        return "LOW", max(0.04, min(sentiment_score, 0.22) - min(mitigation, 0.1))
    if sentiment_score >= 0.5:
        return "LOW", max(0.06, 0.22 + ((0.72 - sentiment_score) * 0.12) - min(mitigation, 0.1))
    if sentiment_score >= 0.3:
        return "MEDIUM", max(0.26, 0.34 + ((0.5 - sentiment_score) * 0.48) - min(mitigation, 0.1))
    return "HIGH", max(0.52, 0.62 + ((0.3 - sentiment_score) * 0.42) - min(mitigation, 0.08))

def analyze_clauses(text):
    """Split text into sentences, analyze each, return structured JSON."""
    text = clean_text(text)
    if not text:
        return {"clauses": [], "overall_risk": "LOW", "confidence": 0.0}
    
    # Sentence tokenization
    sentences = sent_tokenize(text)
    if len(sentences) == 0:
        sentences = [text]  # fallback
    
    clauses = []
    total_risk_score = 0.0
    for sent in sentences[:50]:  # limit to 50 clauses for performance
        if len(sent.strip()) < 10:  # skip very short fragments
            continue
        # Get sentiment
        result = sentiment_pipeline(sent)[0]
        sentiment_score = result['score'] if result['label'] == 'POSITIVE' else 1 - result['score']
        # Determine risk
        risk, final_score = classify_risk(sent, sentiment_score)
        clauses.append({
            "text": sent,
            "risk": risk,
            "score": round(final_score, 3)
        })
        weight = {"HIGH": 1.25, "MEDIUM": 1.0, "LOW": 0.65}[risk]
        total_risk_score += weight * final_score
    
    if not clauses:
        return {"clauses": [], "overall_risk": "LOW", "confidence": 0.0}
    
    # Overall risk from average weighted score
    avg_score = total_risk_score / len(clauses)
    if avg_score >= 0.68:
        overall_risk = "HIGH"
    elif avg_score >= 0.4:
        overall_risk = "MEDIUM"
    else:
        overall_risk = "LOW"
    
    confidence = min(0.95, avg_score + 0.2)  # heuristic confidence
    return {
        "clauses": clauses,
        "overall_risk": overall_risk,
        "confidence": round(confidence, 2)
    }

@app.route('/analyze', methods=['POST'])
def analyze():
    try:
        data = request.get_json()
        if not data or 'text' not in data:
            return jsonify({"error": "Missing 'text' field"}), 400
        text = data['text']
        if len(text) > 20000:
            return jsonify({"error": "Text too long (max 20000 chars)"}), 400
        result = analyze_clauses(text)
        return jsonify(result)
    except Exception as e:
        logging.exception("AI server error")
        return jsonify({"error": str(e)}), 500

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=False)
