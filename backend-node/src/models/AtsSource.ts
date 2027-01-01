import { Document, Schema, model } from "mongoose";

export interface IAtsSource extends Document {
  companyName: string;
  companySlug: string;
  provider: "greenhouse" | "lever" | "ashby";
  boardUrl: string;
  isActive: boolean;
  lastPolledAt?: Date;
  lastJobCount: number;
  errorCount: number;
  createdAt: Date;
  updatedAt: Date;
}

const AtsSourceSchema = new Schema<IAtsSource>(
  {
    companyName: { type: String, required: true, trim: true },
    companySlug: { type: String, required: true, trim: true, lowercase: true },
    provider: {
      type: String,
      enum: ["greenhouse", "lever", "ashby"],
      required: true
    },
    boardUrl: { type: String, required: true, trim: true },
    isActive: { type: Boolean, default: true },
    lastPolledAt: { type: Date, default: undefined },
    lastJobCount: { type: Number, default: 0 },
    errorCount: { type: Number, default: 0 }
  },
  { timestamps: true, collection: "ats_sources" }
);

AtsSourceSchema.index({ provider: 1, companySlug: 1 }, { unique: true });
AtsSourceSchema.index({ isActive: 1, lastPolledAt: 1 });

export const AtsSourceModel = model<IAtsSource>("AtsSource", AtsSourceSchema);
