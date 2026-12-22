"use client";

import { createContext, useContext } from "react";

type ChosenVariant = { id: number; inStock: boolean };

const Context = createContext<ChosenVariant | null>(null);

export const ChosenVariantProvider = Context.Provider;
export const useChosenVariant = () => useContext(Context);
