from fastapi import FastAPI
from pydantic import BaseModel
import numpy as np
import joblib
import os

app = FastAPI()

# ===== Request / Response =====

class PredictRequest(BaseModel):
    difficulty: int
    duration_days: int
    success_count: int
    fail_count: int
    age: int
    gender: int
    category_study: int
    category_exercise: int
    category_lifestyle: int
    category_hobby: int
    category_work: int

class PredictResponse(BaseModel):
    fail_prob: float
    fail_level: str


# ===== 모델 로딩 =====

MODEL_PATH = "goal_failure_model.pkl"
model = None
columns = None

@app.on_event("startup")
def load_model():
    global model, columns
    if not os.path.exists(MODEL_PATH):
        raise RuntimeError("Model file not found")

    bundle = joblib.load(MODEL_PATH)
    model = bundle["model"]
    columns = bundle["columns"]

    print(" XGBoost model loaded")


# ===== 예측 로직 =====

def predict_fail(data: PredictRequest):
    row = [getattr(data, col) for col in columns]
    X = np.array([row])

    fail_prob = float(model.predict_proba(X)[0][1])

    if fail_prob >= 0.55:
        level = "HIGH"
    elif fail_prob >= 0.3:
        level = "MID"
    else:
        level = "LOW"

    return round(fail_prob, 3), level


# ===== API =====

@app.get("/")
def health():
    return {"status": "ok"}

@app.post("/predict", response_model=PredictResponse)
def predict(request: PredictRequest):
    prob, level = predict_fail(request)
    return {
        "fail_prob": prob,
        "fail_level": level
    }
