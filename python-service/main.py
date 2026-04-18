from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer, util
from transformers import pipeline, AutoModelForCausalLM, AutoTokenizer
import numpy as np
import torch
import hashlib
import re
from typing import List, Set, Dict, Any

app = FastAPI(title="Plagiarism Detection NLP Service")

# Load models
print("Loading Similarity Model...")
similarity_model = SentenceTransformer('paraphrase-multilingual-MiniLM-L12-v2')

print("Loading AI Detection Classifier...")
classifier = pipeline(
    "text-classification",
    model="openai-community/roberta-base-openai-detector"
)

# For Perplexity, we use GPT-2 (small)
print("Loading GPT-2 for Perplexity...")
perplexity_tokenizer = AutoTokenizer.from_pretrained("gpt2")
perplexity_model = AutoModelForCausalLM.from_pretrained("gpt2")

class SimilarityRequest(BaseModel):
    source_sentence: str
    sentences: List[str]

class WindowedRequest(BaseModel):
    chunk: str
    target: str

class AIDetectionRequest(BaseModel):
    text: str

class FingerprintRequest(BaseModel):
    text: str
    kgram_size: int = 15
    window_size: int = 10

@app.post("/similarity/windowed")
async def windowed_similarity(request: WindowedRequest):
    """
    Trouve la meilleure similarité entre un chunk
    et une fenêtre glissante dans le texte cible.
    Optimisé via encodage par lots (batching).
    """
    try:
        chunk = request.chunk
        target = request.target
        
        if not chunk or not target or not target.strip():
            return {"similarity": 0.0, "best_matching_window": ""}

        # Encode chunk
        chunk_embedding = similarity_model.encode(chunk, convert_to_tensor=True)
        
        # Découper le texte cible en fenêtres
        words = target.split()
        chunk_words = chunk.split()
        window_size = len(chunk_words)
        
        if len(words) <= window_size:
            target_embedding = similarity_model.encode(target, convert_to_tensor=True)
            score = float(util.cos_sim(chunk_embedding, target_embedding))
            return {"similarity": score, "best_matching_window": target}

        # Création des fenêtres avec un pas de 3 pour l'efficacité
        windows = []
        for i in range(0, len(words) - window_size + 1, 3):
            windows.append(" ".join(words[i:i + window_size]))
        
        if not windows:
            return {"similarity": 0.0, "best_matching_window": ""}

        # Encodage par lots (beaucoup plus rapide qu'au cas par cas)
        window_embeddings = similarity_model.encode(windows, batch_size=32, convert_to_tensor=True, show_progress_bar=False)
        
        # Calcul des scores de similarité cosinus en une seule opération matricielle
        cosine_scores = util.cos_sim(chunk_embedding, window_embeddings)[0]
        
        best_idx = int(torch.argmax(cosine_scores))
        best_score = float(cosine_scores[best_idx])
        
        return {
            "similarity": best_score,
            "best_matching_window": windows[best_idx]
        }
    except Exception as e:
        print(f"Error in windowed_similarity: {str(e)}")
        return {"similarity": 0.0, "best_matching_window": "", "error": str(e)}

@app.post("/similarity")
async def get_similarity(request: SimilarityRequest):
    try:
        if not request.sentences:
            return []
        
        # Encode source and candidates in one call
        embeddings = similarity_model.encode([request.source_sentence] + request.sentences, convert_to_tensor=True)
        
        source_embedding = embeddings[0]
        candidate_embeddings = embeddings[1:]
        
        # Compute cosine similarities via matrix operation
        cosine_scores = util.cos_sim(source_embedding, candidate_embeddings)[0]
        
        return [float(score) for score in cosine_scores]
    except Exception as e:
        print(f"Error in similarity: {str(e)}")
        return [0.0] * len(request.sentences)

@app.post("/detect-ai")
async def detect_ai(request: AIDetectionRequest):
    try:
        text = request.text
        if not text or len(text.split()) < 10:
             return {
                "is_ai": False,
                "confidence": 0.0,
                "verdict": "TEXT_TOO_SHORT",
                "details": {}
            }

        # Pour les longs textes, on analyse 3 segments : Début, Milieu, Fin
        # et on prend le score maximum ou la moyenne pondérée.
        words = text.split()
        segments = []
        
        # Segment 1: Début
        segments.append(" ".join(words[:400]))
        
        # Segment 2: Milieu (si assez long)
        if len(words) > 800:
            mid = len(words) // 2
            segments.append(" ".join(words[mid-200 : mid+200]))
        
        # Segment 3: Fin (si assez long)
        if len(words) > 1200:
            segments.append(" ".join(words[-400:]))

        results_list = []
        
        for segment in segments:
            # 1. Classifier Score
            res = classifier(segment, truncation=True, max_length=512)[0]
            c_score = res['score'] if res['label'] == 'LABEL_1' else 1.0 - res['score']
            
            # 2. Perplexity
            perp = compute_perplexity(segment)
            perp_score = max(0, min(1, (100 - perp) / 80)) if perp < 100 else 0
            
            # 3. Burstiness
            burst = compute_burstiness(segment)
            
            # 4. Linguistic
            ling = analyze_linguistics(segment)
            
            score = (c_score * 0.50 + perp_score * 0.25 + (1.0 - burst) * 0.15 + ling * 0.10)
            results_list.append({
                "score": score,
                "classifier": c_score,
                "perplexity": perp,
                "burstiness": burst,
                "linguistic": ling
            })

        # On prend le score le plus élevé trouvé parmi les segments
        best_analysis = max(results_list, key=lambda x: x['score'])
        final_score = float(best_analysis['score'])

        return {
            "is_ai": bool(final_score > 0.70),
            "confidence": final_score,
            "verdict": "AI" if final_score > 0.70 else "HUMAN",
            "details": {
                "classifier": float(best_analysis['classifier']),
                "perplexity": float(best_analysis['perplexity']),
                "burstiness": float(best_analysis['burstiness']),
                "linguistic": float(best_analysis['linguistic']),
                "segments_analyzed": len(segments)
            }
        }
    except Exception as e:
        print(f"Error in detect_ai: {str(e)}")
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/fingerprint")
async def get_fingerprints(request: FingerprintRequest):
    try:
        text = re.sub(r'\s+', '', request.text.lower())
        if len(text) < request.kgram_size:
            return {"fingerprints": []}

        hashes = []
        for i in range(len(text) - request.kgram_size + 1):
            kgram = text[i:i + request.kgram_size]
            # Use SHA1 then take 8 bytes for a 64-bit integer equivalent
            h = int(hashlib.sha1(kgram.encode('utf-8')).hexdigest()[:16], 16)
            hashes.append(h)

        # Winnowing algorithm
        fingerprints = []
        if not hashes:
            return {"fingerprints": []}

        for i in range(len(hashes) - request.window_size + 1):
            window = hashes[i:i + request.window_size]
            min_val = min(window)
            # Find index of min value (rightmost one)
            min_idx = i + (len(window) - 1 - window[::-1].index(min_val))
            
            # Simple deduplication: only add if not the same as the last one
            if not fingerprints or fingerprints[-1]['pos'] != min_idx:
                fingerprints.append({"hash": min_val, "pos": min_idx})

        return {"fingerprints": [f['hash'] for f in fingerprints]}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

def compute_perplexity(text: str) -> float:
    # Truncate to 1024 tokens for GPT-2
    encodings = perplexity_tokenizer(text, return_tensors="pt", truncation=True, max_length=1024)
    input_ids = encodings.input_ids
    
    with torch.no_grad():
        outputs = perplexity_model(input_ids, labels=input_ids)
        loss = outputs.loss
        perplexity = torch.exp(loss)
        
    return float(perplexity.item())

def compute_burstiness(text: str) -> float:
    # Burstiness: variation in sentence length
    sentences = re.split(r'[.!?]+', text)
    sentences = [s.strip() for s in sentences if s.strip()]
    if len(sentences) < 3:
        return 0.5
    
    lengths = [len(s.split()) for s in sentences]
    mean = np.mean(lengths)
    std = np.std(lengths)
    
    # Coefficient of variation
    cv = std / (mean + 1e-6)
    # Normalize CV to 0-1 (higher is more human)
    return min(1.0, cv / 2.0)

def analyze_linguistics(text: str) -> float:
    # A simple indicator: repetition of words, absence of spelling errors, smooth transitions
    # Here we just check for common repetitive patterns as a proxy
    words = text.lower().split()
    if not words: return 0.0
    
    # Check for repetitive sentence starts
    sentences = re.split(r'[.!?]+', text)
    sentences = [s.strip() for s in sentences if s.strip()]
    if not sentences: return 0.0
    
    starts = [s.split()[0] if s.split() else "" for s in sentences]
    unique_starts_ratio = len(set(starts)) / len(starts)
    
    # Low unique starts ratio = likely AI
    return 1.0 - unique_starts_ratio

class TextRequest(BaseModel):
    text: str

@app.post("/extract-theme")
def extract_theme(request: TextRequest):
    """Extrait les mots-clés principaux du document pour construire une query SerpAPI pertinente."""
    text = request.text[:3000]
    text = re.sub(r'\s+', ' ', text).strip()

    try:
        from sklearn.feature_extraction.text import TfidfVectorizer
        vectorizer = TfidfVectorizer(
            max_features=10,
            ngram_range=(1, 2),
            analyzer='word'
        )
        vectorizer.fit_transform([text])
        keywords = vectorizer.get_feature_names_out().tolist()
        theme_query = " ".join(keywords[:6])
        return {"theme": theme_query, "keywords": keywords}
    except Exception as e:
        # Fallback : mots les plus longs et significatifs
        words = [w for w in text.split() if len(w) > 4][:6]
        theme = " ".join(words)
        return {"theme": theme, "keywords": words}

if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)

