"""Bản gốc của ba benchmark, dùng sklearn, spaCy và MiniLM.

Ứng dụng Spring tính cùng ba phép cosine trong Java
(com.hutech.matching.benchmark.TextBenchmark) nên không cần script này để chạy.
Dùng file này khi muốn đối chiếu với đúng thư viện trong đề bài.

Cài một lần:
    pip install -r python/requirements.txt
    python -m spacy download en_core_web_md

Đọc JSON từ stdin, ghi JSON ra stdout:
    {"profiles": [{"id": 1, "text": "Mục tiêu ... Giới thiệu ..."}]}
"""

import json
import sys
from dataclasses import dataclass

import spacy
from sentence_transformers import SentenceTransformer, util
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity


@dataclass
class BenchMarkingModel:
    source_results: str = ""
    generated_result: str = ""
    model_bert: SentenceTransformer = None
    model_spacy: object = None

    def benchmarking_sklearn(self):
        try:
            if not self.generated_result:
                return 0.0
            matrix = TfidfVectorizer().fit_transform([self.generated_result, self.source_results])
            vectors = matrix.toarray()
            return float(cosine_similarity([vectors[0]], [vectors[1]])[0][0])
        except Exception:
            return 0.0

    def benchmarking_spacy(self):
        try:
            if not self.generated_result:
                return 0.0
            source_docs = self.model_spacy(self.source_results)
            generated_docs = self.model_spacy(self.generated_result)
            return float(generated_docs.similarity(source_docs))
        except Exception:
            return 0.0

    def benchmarking_bert(self):
        try:
            if not self.generated_result:
                return 0.0
            embedding1 = self.model_bert.encode(self.source_results, convert_to_tensor=True)
            embedding2 = self.model_bert.encode(self.generated_result, convert_to_tensor=True)
            return float(util.pytorch_cos_sim(embedding1, embedding2).item())
        except Exception:
            return 0.0


def percent(sklearn_score, spacy_score, bert_score):
    average = (sklearn_score + spacy_score + bert_score) / 3.0
    return round(max(0.0, min(100.0, average * 100.0)), 1)


def main():
    payload = json.load(sys.stdin)
    profiles = payload.get("profiles", [])
    bert = SentenceTransformer("all-MiniLM-L6-v2")
    nlp = spacy.load("en_core_web_md")
    rows = []
    ordered = sorted(profiles, key=lambda item: item["id"])
    for i in range(len(ordered)):
        for j in range(i + 1, len(ordered)):
            left = ordered[i]
            right = ordered[j]
            model = BenchMarkingModel(
                source_results=left.get("text") or "",
                generated_result=right.get("text") or "",
                model_bert=bert,
                model_spacy=nlp,
            )
            sklearn_score = model.benchmarking_sklearn()
            spacy_score = model.benchmarking_spacy()
            bert_score = model.benchmarking_bert()
            rows.append({
                "user1": left["id"],
                "user2": right["id"],
                "sklearn": sklearn_score,
                "spacy": spacy_score,
                "bert": bert_score,
                "percent": percent(sklearn_score, spacy_score, bert_score),
            })
    json.dump(rows, sys.stdout, ensure_ascii=False)


if __name__ == "__main__":
    main()
